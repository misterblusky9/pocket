package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.item.MagnifyingGlassItem;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;

public final class MagnifyingGlassGlowClip {
    private static final float CENTER_X = 8.04F / 16.0F;
    private static final float CENTER_Y = 10.02F / 16.0F;
    private static final float CENTER_Z = 8.0F / 16.0F;
    private static final float HALF = 0.91F * 2.40F / 16.0F;
    private static final float[][] SIGNS = {{-1.0F, -1.0F}, {1.0F, -1.0F}, {1.0F, 1.0F}, {-1.0F, 1.0F}};
    private static final float REACH = 64.0F;
    private static final float[] CORNERS = new float[8];
    private static boolean captured;
    private static float capturedArea;

    public static void beginHands() {
        captured = false;
        capturedArea = 0.0F;
    }

    public static void capture(ItemStack stack, ItemDisplayContext context, boolean leftHand,
                               PoseStack pose, BakedModel model) {
        if (!(stack.getItem() instanceof MagnifyingGlassItem)) return;
        if (context != ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                && context != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) return;
        if (!MagnifyingGlassZoom.isViewing()) return;

        PoseStack transformed = new PoseStack();
        transformed.mulPose(pose.last().pose());
        ClientHooks.handleCameraTransforms(transformed, model, context, leftHand);
        transformed.translate(-0.5F, -0.5F, -0.5F);
        Matrix4f clip = new Matrix4f(RenderSystem.getProjectionMatrix())
                .mul(RenderSystem.getModelViewMatrix()).mul(transformed.last().pose());

        float[] next = new float[8];
        for (int i = 0; i < 4; i++) {
            Vector4f p = new Vector4f(CENTER_X + SIGNS[i][0] * HALF, CENTER_Y + SIGNS[i][1] * HALF, CENTER_Z, 1.0F).mul(clip);
            if (p.w <= 1.0E-5F) return;
            next[i * 2] = p.x / p.w;
            next[i * 2 + 1] = p.y / p.w;
        }
        float area = 0.0F;
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            area += next[i * 2] * next[j * 2 + 1] - next[j * 2] * next[i * 2 + 1];
        }
        area = Math.abs(area) * 0.5F;
        if (!(area > 1.0E-6F) || captured && area <= capturedArea) return;
        System.arraycopy(next, 0, CORNERS, 0, 8);
        captured = true;
        capturedArea = area;
    }

    public static void clip(RenderTarget target) {
        if (!captured) return;
        captured = false;
        if (target == null || !MagnifyingGlassZoom.isViewing()) return;

        float cx = (CORNERS[0] + CORNERS[2] + CORNERS[4] + CORNERS[6]) * 0.25F;
        float cy = (CORNERS[1] + CORNERS[3] + CORNERS[5] + CORNERS[7]) * 0.25F;

        target.bindWrite(true);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ZERO);
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShader(GameRenderer::getPositionShader);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            float px = CORNERS[i * 2], py = CORNERS[i * 2 + 1];
            float qx = CORNERS[j * 2], qy = CORNERS[j * 2 + 1];
            float dx = qx - px, dy = qy - py;
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            if (length < 1.0E-6F) continue;
            dx /= length;
            dy /= length;
            float nx = -dy, ny = dx;
            if (nx * (cx - px) + ny * (cy - py) > 0.0F) {
                nx = -nx;
                ny = -ny;
            }
            float ax = px - dx * REACH, ay = py - dy * REACH;
            float bx = qx + dx * REACH, by = qy + dy * REACH;
            buffer.addVertex(ax, ay, 0.0F);
            buffer.addVertex(bx, by, 0.0F);
            buffer.addVertex(bx + nx * REACH, by + ny * REACH, 0.0F);
            buffer.addVertex(ax, ay, 0.0F);
            buffer.addVertex(bx + nx * REACH, by + ny * REACH, 0.0F);
            buffer.addVertex(ax + nx * REACH, ay + ny * REACH, 0.0F);
        }
        var mesh = buffer.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);

        modelView.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(projection, sorting);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }

    private MagnifyingGlassGlowClip() {}
}
