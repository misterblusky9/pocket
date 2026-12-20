package com.misterblusky9.pocket.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

final class CompressionConduitMaterial {
    private static final RenderType BEACON = RenderType.beaconBeam(
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/beacon_beam.png"), true);
    private static final double EPSILON = 1.0E-8D;
    static final int OUTBOUND_TICKS = 5;
    static final float BREAK_BAND = 0.35F;

    private static final float OUTBOUND_WIDTH = 0.24F;
    private static final float OUTBOUND_SWELL = 1.30F;
    private static final float OUTBOUND_TINT = 0.75F;
    private static final float OUTBOUND_GLOW = 1.3F;
    private static final float NECK_BASE = 0.66F;
    private static final float MUZZLE_FLARE = 0.48F;
    private static final float ATTACHED_TIP_FLARE = 0.52F;
    private static final float LOOSE_TIP_FLARE = -0.30F;
    private static final float FLARE_FALLOFF = 12.0F;
    private static final float LOOSE_TIP_ALPHA = 0.35F;
    private static final double MIN_TEXTURE_SCALE = 0.01D;
    private static final double[] LAYER_WIDTH = {1.0D, 1.55D};
    private static final float[] LAYER_ALPHA = {0.48F, 0.13F};
    private static final float[] LAYER_FLOW = {0.14F, 0.07F};

    private CompressionConduitMaterial() {}

    private static float outbound(float t, float age) {
        if (age < 0.0F || age >= OUTBOUND_TICKS) return 0.0F;
        float near = Math.max(0.0F, 1.0F - Math.abs(t - age / OUTBOUND_TICKS) / OUTBOUND_WIDTH);
        return near * near;
    }

    static float collapse(float t, float cut) {
        float m = Mth.clamp((cut + BREAK_BAND - t) / BREAK_BAND, 0.0F, 1.0F);
        return m * m * (3.0F - 2.0F * m);
    }

    private static float width(float t, float age, boolean attached, float cut) {
        float neck = NECK_BASE + MUZZLE_FLARE * (float) Math.exp(-t * FLARE_FALLOFF)
                + (attached ? ATTACHED_TIP_FLARE : LOOSE_TIP_FLARE) * (float) Math.exp(-(1.0F - t) * FLARE_FALLOFF);
        return neck * (1.0F + OUTBOUND_SWELL * outbound(t, age)) * collapse(t, cut);
    }

    static int tint(int colour, float heat) {
        int r = Math.round(Mth.lerp(heat, (colour >> 16) & 0xFF, 255.0F));
        int g = Math.round(Mth.lerp(heat, (colour >> 8) & 0xFF, 255.0F));
        int b = Math.round(Mth.lerp(heat, colour & 0xFF, 255.0F));
        return (r << 16) | (g << 8) | b;
    }

    static void draw(
            PoseStack pose,
            MultiBufferSource buffer,
            List<Vec3> path,
            int colour,
            double radius,
            double textureScale,
            float ticks,
            float age,
            boolean attached,
            float cut
    ) {
        if (path.size() < 2 || radius <= EPSILON) return;
        int n = path.size();
        double[] distance = new double[n];
        for (int i = 1; i < n; i++) distance[i] = distance[i - 1] + path.get(i - 1).distanceTo(path.get(i));
        double length = distance[n - 1];
        if (length <= EPSILON) return;

        Vec3[][] rings = new Vec3[n][4];
        Vec3 side = null;
        for (int i = 0; i < n; i++) {
            Vec3 tangent = path.get(Math.min(n - 1, i + 1)).subtract(path.get(Math.max(0, i - 1))).normalize();
            if (tangent.lengthSqr() < EPSILON) tangent = new Vec3(0.0D, 0.0D, 1.0D);
            if (side != null) side = side.subtract(tangent.scale(side.dot(tangent)));
            if (side == null || side.lengthSqr() < EPSILON) {
                Vec3 reference = Math.abs(tangent.y) < 0.9D ? new Vec3(0.0D, 1.0D, 0.0D) : new Vec3(1.0D, 0.0D, 0.0D);
                side = tangent.cross(reference);
            }
            side = side.normalize();
            Vec3 up = tangent.cross(side).normalize();
            rings[i][0] = side.add(up);
            rings[i][1] = side.scale(-1.0D).add(up);
            rings[i][2] = side.scale(-1.0D).subtract(up);
            rings[i][3] = side.subtract(up);
        }

        VertexConsumer out = buffer instanceof SuperRenderTypeBuffer early
                ? early.getEarlyBuffer(BEACON)
                : buffer.getBuffer(BEACON);
        for (int layer = 0; layer < LAYER_WIDTH.length; layer++) {
            double layerRadius = radius * LAYER_WIDTH[layer];
            float layerAlpha = LAYER_ALPHA[layer];
            float scroll = ticks * LAYER_FLOW[layer] * (layer == 0 ? -1.0F : 1.0F);
            for (int i = 0; i < n - 1; i++) {
                float a = (float) (distance[i] / length);
                float b = (float) (distance[i + 1] / length);
                if (collapse(a, cut) <= 0.0F && collapse(b, cut) <= 0.0F) continue;
                for (int face = 0; face < 4; face++) {
                    int next = (face + 1) & 3;
                    vertex(out, pose, path.get(i), rings[i][face], layerRadius, a, distance[i], textureScale,
                            0.0F, scroll, colour, layerAlpha, age, attached, cut);
                    vertex(out, pose, path.get(i), rings[i][next], layerRadius, a, distance[i], textureScale,
                            1.0F, scroll, colour, layerAlpha, age, attached, cut);
                    vertex(out, pose, path.get(i + 1), rings[i + 1][next], layerRadius, b, distance[i + 1], textureScale,
                            1.0F, scroll, colour, layerAlpha, age, attached, cut);
                    vertex(out, pose, path.get(i + 1), rings[i + 1][face], layerRadius, b, distance[i + 1], textureScale,
                            0.0F, scroll, colour, layerAlpha, age, attached, cut);
                }
            }
        }
    }

    private static void vertex(
            VertexConsumer out,
            PoseStack pose,
            Vec3 centre,
            Vec3 corner,
            double radius,
            float t,
            double distance,
            double textureScale,
            float u,
            float scroll,
            int colour,
            float alpha,
            float age,
            boolean attached,
            float cut
    ) {
        float heat = outbound(t, age);
        Vec3 point = centre.add(corner.scale(radius * width(t, age, attached, cut)));
        int tint = tint(colour, heat * OUTBOUND_TINT);
        float v = (float) (distance / Math.max(MIN_TEXTURE_SCALE, textureScale)) + scroll;
        float opacity = Mth.clamp(alpha * (1.0F + OUTBOUND_GLOW * heat)
                * (attached ? 1.0F : Mth.lerp(t, 1.0F, LOOSE_TIP_ALPHA)), 0.0F, 1.0F);
        out.addVertex(pose.last().pose(), (float) point.x, (float) point.y, (float) point.z)
                .setColor(((tint >> 16) & 0xFF) / 255.0F, ((tint >> 8) & 0xFF) / 255.0F, (tint & 0xFF) / 255.0F, opacity)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), (float) corner.x, (float) corner.y, (float) corner.z);
    }
}
