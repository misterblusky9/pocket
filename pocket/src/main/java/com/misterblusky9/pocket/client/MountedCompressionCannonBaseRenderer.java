package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.block.ModBlockEntities;
import com.misterblusky9.pocket.block.ModBlocks;
import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlock;
import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;

import java.util.Map;
import java.util.WeakHashMap;

public final class MountedCompressionCannonBaseRenderer
        extends SmartBlockEntityRenderer<MountedCompressionCannonBaseBlockEntity> {
    static final PartialModel DIAL = PartialModel.of(ResourceLocation.fromNamespaceAndPath(
            PocketSized.MOD_ID, "block/mounted_compression_cannon/base_dial"));

    private static final Map<MountedCompressionCannonBaseBlockEntity, CompressionCogSpin> SWEEPS = new WeakHashMap<>();

    public MountedCompressionCannonBaseRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    public static void init() {}

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                ModBlockEntities.MOUNTED_COMPRESSION_CANNON_BASE.get(),
                MountedCompressionCannonBaseRenderer::new
        );
    }

    @Override
    protected void renderSafe(
            MountedCompressionCannonBaseBlockEntity be, float partialTicks, PoseStack ms,
            MultiBufferSource buffer, int light, int overlay
    ) {
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);

        BlockState state = be.getBlockState();
        Direction facing = state.hasProperty(MountedCompressionCannonBaseBlock.FACING)
                ? state.getValue(MountedCompressionCannonBaseBlock.FACING)
                : Direction.NORTH;
        float progress = Mth.lerp(partialTicks, be.prevDialState, be.dialState);
        Vec3 pivot = MountedCompressionCannonBaseBlockEntity.DIAL_PIVOT;
        Vec3 axis = MountedCompressionCannonBaseBlockEntity.GAUGE_NORMAL;

        ms.pushPose();
        ms.translate(0.5F, 0.5F, 0.5F);
        ms.mulPose(Axis.YP.rotationDegrees(-((facing.toYRot() + 180.0F) % 360.0F)));
        ms.translate(-0.5F, -0.5F, -0.5F);
        ms.translate(pivot.x, pivot.y, pivot.z);
        ms.mulPose(new Quaternionf().rotationAxis(
                (float) Math.toRadians(-90.0F * progress), (float) axis.x, (float) axis.y, (float) axis.z));
        ms.translate(-pivot.x, -pivot.y, -pivot.z);
        CachedBuffers.partial(DIAL, state).light(light).renderInto(ms, buffer.getBuffer(RenderType.cutout()));
        ms.popPose();

        renderSweep(be, state, facing, partialTicks, ms, buffer);
    }

    private static void renderSweep(
            MountedCompressionCannonBaseBlockEntity be, BlockState state, Direction facing,
            float partialTicks, PoseStack ms, MultiBufferSource buffer
    ) {
        CompressionCogSpin sweep = SWEEPS.computeIfAbsent(be, ignored -> new CompressionCogSpin());
        float renderTicks = AnimationTickHolder.getRenderTime(be.getLevel());
        float delta = sweep.frame(renderTicks);

        int barrels = be.barrelCount();
        boolean fed = be.isFed() && barrels > 0;
        float frontWidth = CompressionGunSweep.CANNON.frontWidth();
        float length = MountedCompressionCannonBaseBlockEntity.sweepLength(barrels);
        float full = length + frontWidth;
        float charge = be.chargeProgress(partialTicks);

        if (fed) {
            sweep.source = Math.min(frontWidth,
                    charge * frontWidth / MountedCompressionCannonBaseBlockEntity.LENS_IGNITE_TICKS);
            float swept = charge - MountedCompressionCannonBaseBlockEntity.SWEEP_START_TICKS;
            sweep.sweep = swept <= 0.0F ? 0.0F
                    : Math.min(full, swept * MountedCompressionCannonBaseBlockEntity.SWEEP_BLOCKS_PER_TICK);
        } else {
            sweep.source = Math.max(0.0F, sweep.source - delta * frontWidth / CompressionGunSweep.RETRACT_TICKS);
            sweep.sweep = Math.max(0.0F, sweep.sweep - delta * full / CompressionGunSweep.RETRACT_TICKS);
        }
        if (!(sweep.source > 0.0F || sweep.sweep > 0.0F)) return;

        ms.pushPose();
        ms.translate(0.5F, 0.5F, 0.5F);
        ms.mulPose(Axis.YP.rotationDegrees(MountedCompressionCannonBaseBlockEntity.gaugeYaw(facing)));
        CompressionGunSweep.renderCannon(
                Minecraft.getInstance().getBlockRenderer().getBlockModel(
                        ModBlocks.MOUNTED_COMPRESSION_CANNON_BASE.get().defaultBlockState()),
                sweep.source, sweep.sweep, length, barrels, be.isGrowing(), renderTicks, ms, buffer);
        ms.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(MountedCompressionCannonBaseBlockEntity be) {
        return true;
    }
}
