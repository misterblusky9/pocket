package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.block.ModBlockEntities;
import com.misterblusky9.pocket.block.ModBlocks;
import com.misterblusky9.pocket.block.SubspaceCompressorCoreBlockEntity;
import com.misterblusky9.pocket.compression.WideBeam;
import com.misterblusky9.pocket.item.ShrinkrayFuel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import dev.simulated_team.simulated.index.SimRenderTypes;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class SubspaceCompressorCoreRenderer extends KineticBlockEntityRenderer<SubspaceCompressorCoreBlockEntity> {
    static final PartialModel GEAR = partial("subspace_compressor_core/gear");
    static final PartialModel TANK_LEVITITE = partial("subspace_compressor_core/tank_levitite");
    static final PartialModel TANK_WARPED_OIL = partial("subspace_compressor_core/tank_warped_oil");
    static final PartialModel CRYSTAL_ON = partial("subspace_compressor_core/crystal_on");
    static final PartialModel CRYSTAL_OFF = partial("subspace_compressor_core/crystal_off");
    static final PartialModel PEARLESCENT_GEAR = partial("pearlescent_subspace_compressor_core/gear");
    static final PartialModel PEARLESCENT_TANK_LEVITITE = partial("pearlescent_subspace_compressor_core/tank_levitite");

    static final int SHRINK = 0x9AF0FF;
    static final int GROW = 0xFFE04A;

    static final float BEAM_ALPHA = 0.95F;
    private static final float BEAM_WIDTH = 8.0F / 16.0F;
    private static final float BEAM_START = 12.5F / 16.0F;
    private static final float MUZZLE = (float) SubspaceCompressorCoreBlockEntity.MUZZLE;
    static final float BEAM_FLARE = 0.025F;
    private static final float LENS_ROLL = 45.0F;

    public SubspaceCompressorCoreRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    private static PartialModel partial(String name) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(
                PocketSized.MOD_ID, "block/" + name));
    }

    private static boolean pearlescent(BlockState state) {
        return state.is(ModBlocks.PEARLESCENT_SUBSPACE_COMPRESSOR_CORE.get());
    }

    static PartialModel gear(BlockState state) {
        return pearlescent(state) ? PEARLESCENT_GEAR : GEAR;
    }

    public static void init() {}

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                ModBlockEntities.SUBSPACE_COMPRESSOR_CORE.get(),
                SubspaceCompressorCoreRenderer::new
        );
    }

    public static void registerVisual(FMLClientSetupEvent event) {
        event.enqueueWork(() -> SimpleBlockEntityVisualizer
                .builder(ModBlockEntities.SUBSPACE_COMPRESSOR_CORE.get())
                .factory(SubspaceCompressorCoreVisual::new)
                .skipVanillaRender(be -> false)
                .apply());
    }

    private static SuperByteBuffer facingPartial(PartialModel partial, BlockState state, Direction facing) {
        return CachedBuffers.partialDirectional(partial, state, facing, () -> {
            PoseStack pose = new PoseStack();
            TransformStack.of(pose)
                    .center()
                    .rotate(SubspaceCompressorCoreGear.facing(facing))
                    .uncenter();
            return pose;
        });
    }

    @Override
    protected BlockState getRenderedBlockState(SubspaceCompressorCoreBlockEntity be) {
        return shaft(getRotationAxisOf(be));
    }

    @Override
    protected void renderSafe(
            SubspaceCompressorCoreBlockEntity be,
            float partialTicks,
            PoseStack pose,
            MultiBufferSource buffer,
            int light,
            int overlay
    ) {
        super.renderSafe(be, partialTicks, pose, buffer, light, overlay);
        CompressionCogSpin spin = SubspaceCompressorCoreGear.spin(be, partialTicks);
        if (!VisualizationManager.supportsVisualization(be.getLevel())) {
            renderGear(be, spin, pose, buffer, light);
        }
        renderSweep(be, spin, SubspaceCompressorCoreGear.sweep(be, partialTicks), pose, buffer);
        if (be.hasFuel()) {
            BlockState state = be.getBlockState();
            facingPartial(be.storedFuel() == ShrinkrayFuel.WARPED_OIL ? TANK_WARPED_OIL
                    : pearlescent(state) ? PEARLESCENT_TANK_LEVITITE : TANK_LEVITITE, state, be.facing())
                    .light(light)
                    .renderInto(pose, buffer.getBuffer(RenderType.translucent()));
        }
        renderCrystal(be, pose, buffer, light);
        renderBeam(be, pose, buffer);
    }

    private static void renderGear(
            SubspaceCompressorCoreBlockEntity be,
            CompressionCogSpin spin,
            PoseStack pose,
            MultiBufferSource buffer,
            int light
    ) {
        Direction facing = be.facing();
        facingPartial(gear(be.getBlockState()), be.getBlockState(), facing)
                .rotateCentered(AngleHelper.rad(spin.angle),
                        Direction.get(Direction.AxisDirection.POSITIVE, facing.getAxis()))
                .light(spin.glowingLight(light))
                .renderInto(pose, buffer.getBuffer(RenderType.cutout()));
    }

    private static void renderSweep(
            SubspaceCompressorCoreBlockEntity be,
            CompressionCogSpin spin,
            CompressionCogSpin sweep,
            PoseStack pose,
            MultiBufferSource buffer
    ) {
        if (!(sweep.source > 0.0F || sweep.sweep > 0.0F)) return;
        Direction facing = be.facing();
        float spinSign = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? -1.0F : 1.0F;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(SubspaceCompressorCoreGear.facing(facing));
        CompressionGunSweep.render(
                SubspaceCompressorCoreGear.SWEEP, GEAR.get(), sweep.source, sweep.sweep, sweep.growing,
                AnimationTickHolder.getRenderTime(be.getLevel()), pose, buffer,
                cog -> cog.mulPose(Axis.ZP.rotationDegrees(spinSign * spin.angle)));
        pose.popPose();
    }

    private static int tint(SubspaceCompressorCoreBlockEntity be) {
        return be.beamGrowing() ? GROW : SHRINK;
    }

    private static void renderCrystal(
            SubspaceCompressorCoreBlockEntity be,
            PoseStack pose,
            MultiBufferSource buffer,
            int light
    ) {
        boolean active = be.isSpooling();
        int tint = active ? tint(be) : 0xFFFFFF;
        facingPartial(active ? CRYSTAL_ON : CRYSTAL_OFF, be.getBlockState(), be.facing())
                .light(be.isBeaming() ? LightTexture.FULL_BRIGHT : light)
                .disableDiffuse()
                .color((tint >> 16) & 0xFF, (tint >> 8) & 0xFF, tint & 0xFF, 255)
                .renderInto(pose, buffer.getBuffer(SimRenderTypes.lens()));
    }

    private static void renderBeam(SubspaceCompressorCoreBlockEntity be, PoseStack pose, MultiBufferSource buffer) {
        WideBeam.Trace trace = be.trace();
        if (trace == null || !be.isBeaming()) return;
        float maxLength = be.beamLength();
        float length = Float.isNaN(be.previewReach())
                ? (float) trace.localLength(maxLength)
                : Math.min(be.previewReach(), maxLength);

        pose.pushPose();
        TransformStack.of(pose)
                .center()
                .rotate(SubspaceCompressorCoreGear.facing(be.facing()))
                .rotateYDegrees(180)
                .translate(0, 0, BEAM_START)
                .rotateZDegrees(LENS_ROLL);
        pose.scale(BEAM_WIDTH, BEAM_WIDTH, 1.0F);
        pose.translate(-0.5F, -0.5F, 0.0F);

        int tint = tint(be);
        drawBeam(pose, buffer, tint, maxLength, length);
        pose.popPose();
    }

    private static void drawBeam(PoseStack pose, MultiBufferSource buffer, int tint, float maxLength, float length) {
        float far = MUZZLE - BEAM_START + length;
        if (far <= 0.0F || maxLength <= 0.0F) return;
        length = Math.max(length, 0.01F);

        VertexConsumer builder = buffer instanceof SuperRenderTypeBuffer late
                ? late.getLateBuffer(PocketRenderTypes.COMPRESSOR_BEAM)
                : buffer.getBuffer(PocketRenderTypes.COMPRESSOR_BEAM);

        float lengthFrac = length / maxLength;
        float offset = lengthFrac * BEAM_FLARE;
        float endU = 1.0F + 1.0F / length;
        float red = ((tint >> 16) & 0xFF) / 255.0F;
        float green = ((tint >> 8) & 0xFF) / 255.0F;
        float blue = (tint & 0xFF) / 255.0F;
        float endAlpha = BEAM_ALPHA * (1.0F - lengthFrac);

        pose.pushPose();
        Quaternionf quarter = Axis.ZN.rotationDegrees(90);
        for (int i = 0; i < 4; i++) {
            Matrix4f matrix = pose.last().pose();
            vertex(builder, matrix, 0, 0, 0, red, green, blue, BEAM_ALPHA, 0, endU);
            vertex(builder, matrix, 1, 0, 0, red, green, blue, BEAM_ALPHA, 0, endU);
            vertex(builder, matrix, 1 + offset, -offset, far, red, green, blue, endAlpha, endU, endU);
            vertex(builder, matrix, -offset, -offset, far, red, green, blue, endAlpha, endU, endU);
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(quarter);
            pose.translate(-0.5, -0.5, -0.5);
        }
        pose.popPose();
    }

    private static void vertex(
            VertexConsumer builder, Matrix4f matrix, float x, float y, float z,
            float red, float green, float blue, float alpha, float u, float v
    ) {
        builder.addVertex(matrix, x, y, z)
                .setColor(red, green, blue, alpha)
                .setUv(u, v)
                .setLight(LightTexture.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(0.0F, 1.0F, 0.0F);
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull SubspaceCompressorCoreBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
