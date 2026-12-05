package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlock;
import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlockEntity;
import com.misterblusky9.pocket.compression.EntityCompressionTargeting;
import net.createmod.catnip.data.Pair;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.createmod.ponder.api.element.PonderElement;
import net.createmod.ponder.api.element.PonderSceneElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class PonderCannonBeam extends PonderElementBase implements PonderSceneElement {
    private final BlockPos base;
    private final UUID id;
    private CompressionBeamRenderer.@Nullable Detached beam;
    private @Nullable CompressionBeamOwner owner;

    public PonderCannonBeam(BlockPos base) {
        this.base = base.immutable();
        this.id = UUID.nameUUIDFromBytes(("pocket:ponder_cannon/" + base.asLong()).getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void tick(PonderScene scene) {
        PonderLevel level = scene.getWorld();
        MountedCompressionCannonBaseBlockEntity cannon =
                level.getBlockEntity(this.base) instanceof MountedCompressionCannonBaseBlockEntity found ? found : null;
        boolean firing = cannon != null && cannon.isFiring()
                && MountedCompressionCannonBaseBlock.muzzle(level, this.base) != null;

        if (firing && (this.beam == null || !this.beam.firing())) {
            this.owner = new SceneOwner(cannon, level, this.base, scene);
            this.beam = CompressionBeamRenderer.detached(this.id, cannon.isGrowing());
        }
        if (this.beam == null) return;

        if (firing) this.beam.growing(cannon.isGrowing());
        else this.beam.stop();
        if (this.beam.tick(this.owner, level)) {
            this.beam = null;
            this.owner = null;
        }
    }

    @Override
    public void reset(PonderScene scene) {
        this.beam = null;
        this.owner = null;
    }

    @Override
    public void renderFirst(PonderLevel world, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {}

    @Override
    public void renderLayer(
            PonderLevel world, MultiBufferSource buffer, RenderType type, GuiGraphics graphics, float partialTicks
    ) {}

    @Override
    public void renderLast(PonderLevel world, MultiBufferSource buffer, GuiGraphics graphics, float partialTicks) {
        if (this.beam == null || !(buffer instanceof SuperRenderTypeBuffer late)) return;
        this.beam.render(graphics.pose(), late, Vec3.ZERO, partialTicks, this.owner, world);
    }

    private static final class SceneOwner extends SubspaceCompressorClient.CannonOwner {
        private final PonderScene scene;

        private SceneOwner(MountedCompressionCannonBaseBlockEntity anchor, Level level, BlockPos pos, PonderScene scene) {
            super(anchor, level, pos);
            this.scene = scene;
        }

        @Override
        public BlockHitResult clip(Level level, Vec3 from, Vec3 to) {
            PonderLevel world = this.scene.getWorld();
            BlockHitResult nearest = BlockHitResult.miss(to, Direction.UP, BlockPos.containing(to));
            double best = Double.MAX_VALUE;
            for (PonderElement element : this.scene.getElements()) {
                if (!(element instanceof WorldSectionElement section) || !section.isVisible()) continue;
                Pair<Vec3, BlockHitResult> hit = section.rayTrace(world, from, to);
                if (hit == null) continue;
                double distance = from.distanceToSqr(hit.getFirst());
                if (distance >= best) continue;
                best = distance;
                BlockHitResult local = hit.getSecond();
                nearest = new BlockHitResult(hit.getFirst(), local.getDirection(), local.getBlockPos(), false);
            }
            return nearest;
        }

        @Override
        public EntityCompressionTargeting.@Nullable Target entityTarget(double range) {
            return null;
        }
    }
}
