package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.QuadTransformers;

final class LensGlow {
    static final ResourceLocation PORT = ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/shrinkray_port");
    static final ResourceLocation PEARLESCENT_PORT =
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/pearlescent_shrinkray_port");
    private static final float PORT_FRAME = 10.0F / 32.0F;

    private LensGlow() {}

    static boolean on(BakedQuad quad, ResourceLocation sheet) {
        return quad.getSprite().contents().name().equals(sheet);
    }

    static boolean port(BakedQuad quad) {
        return on(quad, PORT) || on(quad, PEARLESCENT_PORT);
    }

    static BakedQuad port(BakedQuad quad, boolean growing) {
        return shifted(quad, growing ? PORT_FRAME * 2.0F : PORT_FRAME, 0.0F);
    }

    static BakedQuad lit(BakedQuad quad, boolean growing) {
        return shifted(quad, growing ? 0.5F : 0.0F, 0.5F);
    }

    private static BakedQuad shifted(BakedQuad quad, float u, float v) {
        TextureAtlasSprite sprite = quad.getSprite();
        float du = (sprite.getU1() - sprite.getU0()) * u;
        float dv = (sprite.getV1() - sprite.getV0()) * v;
        int[] data = quad.getVertices().clone();
        for (int vertex = 0; vertex < 4; vertex++) {
            int uv = vertex * IQuadTransformer.STRIDE + IQuadTransformer.UV0;
            data[uv] = Float.floatToRawIntBits(Float.intBitsToFloat(data[uv]) + du);
            data[uv + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(data[uv + 1]) + dv);
        }
        BakedQuad lit = new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), sprite, false, false);
        QuadTransformers.settingMaxEmissivity().processInPlace(lit);
        return lit;
    }
}
