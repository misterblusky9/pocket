package com.misterblusky9.pocket.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.simulated_team.simulated.index.SimRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class MuzzleFlash {
    record Shape(float centreX, float centreY, float faceZ, float half, float flare, float depth) {}

    record Placement(Shape shape, Vec3 origin, Vec3 x, Vec3 y, Vec3 z) {
        private Vec3 apply(float px, float py, float pz) {
            return this.origin.add(this.x.scale(px)).add(this.y.scale(py)).add(this.z.scale(pz));
        }
    }

    static final Shape GUN = new Shape(
            8.00664F / 16.0F - 0.5F, 8.6F / 16.0F - 0.5F, -0.5F, 2.0F / 16.0F, 0.55F / 16.0F, 1.92F / 16.0F);
    static final Shape CANNON = new Shape(
            0.0F, 1.0F / 16.0F, -0.5F, 5.0F / 16.0F, 2.205F / 16.0F, 7.69F / 16.0F);

    private static final float ALPHA = 0.95F;
    private static final float[] SHRINK = {0x9A / 255.0F, 0xF0 / 255.0F, 0xFF / 255.0F};
    private static final float[] GROW = {0xFF / 255.0F, 0xE0 / 255.0F, 0x4A / 255.0F};
    private static final int[][] SIDES = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    private MuzzleFlash() {}

    static void gun(PoseStack ms, MultiBufferSource buffer, Player player, boolean growing, float partialTick) {
        if (player == null) return;
        float glow = CompressionBeamRenderer.muzzleGlow(player.getUUID(), partialTick);
        if (glow <= 0.001F) return;
        Matrix4f matrix = ms.last().pose();
        draw(buffer, GUN, growing, glow, (x, y, z) -> new Vec3(x, y, z), matrix);
    }

    static void placed(PoseStack ms, MultiBufferSource buffer, Placement placement, Vec3 camera,
                       boolean growing, float glow) {
        if (placement == null || glow <= 0.001F) return;
        Matrix4f matrix = ms.last().pose();
        draw(buffer, placement.shape(), growing, glow, (x, y, z) -> placement.apply(x, y, z).subtract(camera), matrix);
    }

    private interface Frame {
        Vec3 at(float x, float y, float z);
    }

    private static void draw(MultiBufferSource buffer, Shape shape, boolean growing, float glow, Frame frame,
                             Matrix4f matrix) {
        float alpha = ALPHA * glow;
        float[] tint = growing ? GROW : SHRINK;
        VertexConsumer builder = buffer.getBuffer(SimRenderTypes.laser());
        float half = shape.half();
        float far = half + shape.flare();
        for (int[] side : SIDES) {
            float nx = side[0], ny = side[1];
            float tx = -ny, ty = nx;
            vertex(builder, matrix, frame, shape, nx * half + tx * half, ny * half + ty * half, 0.0F, 1.0F, tint, alpha);
            vertex(builder, matrix, frame, shape, nx * half - tx * half, ny * half - ty * half, 0.0F, 1.0F, tint, alpha);
            vertex(builder, matrix, frame, shape, nx * far - tx * far, ny * far - ty * far, -shape.depth(), 2.0F, tint, alpha);
            vertex(builder, matrix, frame, shape, nx * far + tx * far, ny * far + ty * far, -shape.depth(), 2.0F, tint, alpha);
        }
    }

    private static void vertex(VertexConsumer builder, Matrix4f matrix, Frame frame, Shape shape,
                               float x, float y, float z, float u, float[] tint, float alpha) {
        Vec3 point = frame.at(shape.centreX() + x, shape.centreY() + y, shape.faceZ() + z);
        builder.addVertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                .setColor(tint[0], tint[1], tint[2], alpha)
                .setUv(u, 2.0F)
                .setLight(LightTexture.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(0.0F, 1.0F, 0.0F);
    }
}
