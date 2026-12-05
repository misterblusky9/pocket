package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.ModBlockEntities;
import com.misterblusky9.pocket.block.ShrinkpadBlock;
import com.misterblusky9.pocket.block.ShrinkpadBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

public final class ShrinkpadRenderer implements BlockEntityRenderer<ShrinkpadBlockEntity> {
    private static final float BASE = (float) ShrinkpadBlock.TOP;
    private static final float HEIGHT = (float) ShrinkpadBlock.FIELD_HEIGHT;
    private static final float ALPHA = SubspaceCompressorCoreRenderer.BEAM_ALPHA;
    private static final float FLARE = SubspaceCompressorCoreRenderer.BEAM_FLARE;
    private static final float END_U = 1.0F + 1.0F / HEIGHT;

    public ShrinkpadRenderer(BlockEntityRendererProvider.Context context) {}

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.SHRINKPAD.get(), ShrinkpadRenderer::new);
    }

    @Override
    public void render(
            ShrinkpadBlockEntity be,
            float partialTicks,
            PoseStack pose,
            MultiBufferSource buffer,
            int light,
            int overlay
    ) {
        Level level = be.getLevel();
        if (level == null) return;
        BlockPos pos = be.getBlockPos();
        Boolean growing = ShrinkpadField.growing(level, pos);
        if (growing != null) renderField(level, pos, growing, pose, buffer);
    }

    private static void renderField(Level level, BlockPos pos, boolean growing, PoseStack pose, MultiBufferSource buffer) {
        VertexConsumer builder = buffer instanceof SuperRenderTypeBuffer late
                ? late.getLateBuffer(PocketRenderTypes.COMPRESSOR_BEAM)
                : buffer.getBuffer(PocketRenderTypes.COMPRESSOR_BEAM);
        int tint = growing ? SubspaceCompressorCoreRenderer.GROW : SubspaceCompressorCoreRenderer.SHRINK;
        float red = ((tint >> 16) & 0xFF) / 255.0F;
        float green = ((tint >> 8) & 0xFF) / 255.0F;
        float blue = (tint & 0xFF) / 255.0F;
        Matrix4f matrix = pose.last().pose();
        float top = BASE + HEIGHT;

        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (ShrinkpadField.lit(level, pos.relative(side))) continue;
            Direction left = side.getClockWise();
            Direction right = side.getCounterClockWise();
            float leftFlare = ShrinkpadField.lit(level, pos.relative(left)) ? 0.0F : FLARE;
            float rightFlare = ShrinkpadField.lit(level, pos.relative(right)) ? 0.0F : FLARE;
            float ox = side.getStepX() * 0.5F, oz = side.getStepZ() * 0.5F;
            float lx = left.getStepX() * 0.5F, lz = left.getStepZ() * 0.5F;
            float rx = -lx, rz = -lz;
            float fx = side.getStepX() * FLARE, fz = side.getStepZ() * FLARE;

            vertex(builder, matrix, 0.5F + ox + lx, BASE, 0.5F + oz + lz, red, green, blue, ALPHA, 0);
            vertex(builder, matrix, 0.5F + ox + rx, BASE, 0.5F + oz + rz, red, green, blue, ALPHA, 0);
            vertex(builder, matrix,
                    0.5F + ox + rx + fx + right.getStepX() * rightFlare, top,
                    0.5F + oz + rz + fz + right.getStepZ() * rightFlare,
                    red, green, blue, 0.0F, END_U);
            vertex(builder, matrix,
                    0.5F + ox + lx + fx + left.getStepX() * leftFlare, top,
                    0.5F + oz + lz + fz + left.getStepZ() * leftFlare,
                    red, green, blue, 0.0F, END_U);
        }
    }

    private static void vertex(
            VertexConsumer builder, Matrix4f matrix, float x, float y, float z,
            float red, float green, float blue, float alpha, float u
    ) {
        builder.addVertex(matrix, x, y, z)
                .setColor(red, green, blue, alpha)
                .setUv(u, END_U)
                .setLight(LightTexture.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(0.0F, 1.0F, 0.0F);
    }

    @Override
    public @NotNull AABB getRenderBoundingBox(@NotNull ShrinkpadBlockEntity be) {
        return new AABB(be.getBlockPos()).expandTowards(0.0D, HEIGHT, 0.0D).inflate(FLARE);
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull ShrinkpadBlockEntity be) {
        return true;
    }
}
