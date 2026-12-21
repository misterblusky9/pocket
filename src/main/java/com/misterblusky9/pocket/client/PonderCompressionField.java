package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.createmod.ponder.api.element.PonderSceneElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.createmod.ponder.foundation.element.WorldSectionElementImpl;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = PocketSized.MOD_ID, value = Dist.CLIENT)
public final class PonderCompressionField extends PonderElementBase implements PonderSceneElement {
    private static final long STALE_MILLIS = 3000L;
    private static final float CAMERA_DISTANCE = 1000.0F;
    private static final List<Queued> QUEUE = new ArrayList<>();
    private static final Set<PonderCompressionField> LIVE = Collections.newSetFromMap(new IdentityHashMap<>());

    private final WorldSectionElement section;
    private final List<BlockPos> blocks;
    private final BlockPos seed;
    private final int acquireTicks;
    private final boolean growing;
    private final Vec3 centre;
    private CompressionFieldRenderer.Standalone field;
    private boolean built;
    private boolean released;
    private long lastSeen = Util.getMillis();

    public PonderCompressionField(
            WorldSectionElement section,
            Iterable<BlockPos> blocks,
            BlockPos seed,
            int acquireTicks,
            boolean growing
    ) {
        this.section = section;
        this.blocks = new ArrayList<>();
        blocks.forEach(pos -> this.blocks.add(pos.immutable()));
        this.seed = seed.immutable();
        this.acquireTicks = acquireTicks;
        this.growing = growing;
        double x = 0.0D, y = 0.0D, z = 0.0D;
        for (BlockPos pos : this.blocks) {
            x += pos.getX() + 0.5D;
            y += pos.getY() + 0.5D;
            z += pos.getZ() + 0.5D;
        }
        int count = Math.max(1, this.blocks.size());
        this.centre = new Vec3(x / count, y / count, z / count);
        setVisible(true);
    }

    public void pulse() {
        if (this.field != null) this.field.pulse();
    }

    public void release() {
        this.released = true;
        if (this.field != null) this.field.release();
    }

    @Override
    public void tick(PonderScene scene) {
        this.lastSeen = Util.getMillis();
        if (!this.built) {
            this.built = true;
            this.field = CompressionFieldRenderer.Standalone.over(
                    scene.getWorld(), this.blocks, this.seed, this.acquireTicks, this.growing);
            if (this.field != null) {
                LIVE.add(this);
                if (this.released) this.field.release();
            }
        }
        if (this.field == null) return;
        this.field.tick();
        if (this.field.finished()) dispose();
    }

    @Override
    public void reset(PonderScene scene) {
        dispose();
    }

    @Override
    public void renderFirst(PonderLevel world, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {}

    @Override
    public void renderLayer(PonderLevel world, MultiBufferSource buffer, RenderType type, GuiGraphics graphics,
                            float partialTicks) {}

    @Override
    public void renderLast(PonderLevel world, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {
        this.lastSeen = Util.getMillis();
        if (this.field == null || !this.section.isVisible()) return;
        PoseStack stack = new PoseStack();
        stack.last().pose().set(graphics.pose().last().pose());
        stack.last().normal().set(graphics.pose().last().normal());
        if (this.section instanceof WorldSectionElementImpl impl) impl.transformMS(stack, partialTicks);
        QUEUE.add(new Queued(this, new Matrix4f(stack.last().pose()), partialTicks));
    }

    public static void flush() {
        if (QUEUE.isEmpty()) return;
        List<Queued> queued = new ArrayList<>(QUEUE);
        QUEUE.clear();
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        RenderSystem.disableCull();
        Matrix4f projection = RenderSystem.getProjectionMatrix();
        for (Queued entry : queued) {
            CompressionFieldRenderer.Standalone field = entry.owner.field;
            if (field == null) continue;
            Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(entry.pose);
            Vector3f towardViewer = new Matrix4f(modelView).invert()
                    .transformDirection(new Vector3f(0.0F, 0.0F, 1.0F));
            if (towardViewer.lengthSquared() < 1.0E-12F) continue;
            towardViewer.normalize(CAMERA_DISTANCE);
            Vector3f camera = new Vector3f(
                    (float) entry.owner.centre.x, (float) entry.owner.centre.y, (float) entry.owner.centre.z)
                    .add(towardViewer);
            field.draw(modelView, projection, camera, entry.partialTicks);
        }
        if (cull) RenderSystem.enableCull();
        if (blend) RenderSystem.enableBlend();
    }

    @SubscribeEvent
    public static void sweep(ClientTickEvent.Post event) {
        if (LIVE.isEmpty()) return;
        long now = Util.getMillis();
        for (PonderCompressionField element : new ArrayList<>(LIVE)) {
            if (now - element.lastSeen > STALE_MILLIS) element.dispose();
        }
    }

    private void dispose() {
        LIVE.remove(this);
        if (this.field != null) {
            this.field.close();
            this.field = null;
        }
    }

    private record Queued(PonderCompressionField owner, Matrix4f pose, float partialTicks) {}
}
