package com.misterblusky9.pocket.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class StableShading extends BakedModelWrapper<BakedModel> {
    private static final float AXIAL = 0.999F;
    private static final float EDGE = 1.0E-4F;

    private final Map<BakedQuad, BakedQuad> stable = new ConcurrentHashMap<>();

    StableShading(BakedModel original) {
        super(original);
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                             @NotNull RandomSource rand) {
        return stabilise(super.getQuads(state, side, rand));
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                             @NotNull RandomSource rand, @NotNull ModelData data,
                                             @Nullable RenderType renderType) {
        return stabilise(super.getQuads(state, side, rand, data, renderType));
    }

    private List<BakedQuad> stabilise(List<BakedQuad> quads) {
        if (quads.isEmpty()) return quads;
        List<BakedQuad> out = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) out.add(this.stable.computeIfAbsent(quad, StableShading::stabilise));
        return out;
    }

    private static BakedQuad stabilise(BakedQuad quad) {
        int[] vertices = quad.getVertices();
        Vector3f[] corners = new Vector3f[4];
        for (int vertex = 0; vertex < 4; vertex++) {
            int at = vertex * IQuadTransformer.STRIDE + IQuadTransformer.POSITION;
            corners[vertex] = new Vector3f(Float.intBitsToFloat(vertices[at]),
                    Float.intBitsToFloat(vertices[at + 1]), Float.intBitsToFloat(vertices[at + 2]));
        }
        Vector3f normal = new Vector3f(corners[2]).sub(corners[1])
                .cross(new Vector3f(corners[0]).sub(corners[1])).normalize();
        if (!normal.isFinite()) return quad;

        boolean axial = Math.max(Math.abs(normal.x), Math.max(Math.abs(normal.y), Math.abs(normal.z))) >= AXIAL;
        if (axial) {
            if (!quad.hasAmbientOcclusion() || onBoundary(quad.getDirection(), corners)) return quad;
            return new BakedQuad(vertices.clone(), quad.getTintIndex(), quad.getDirection(), quad.getSprite(),
                    quad.isShade(), false);
        }
        if (!quad.isShade()) {
            return new BakedQuad(vertices.clone(), quad.getTintIndex(), quad.getDirection(), quad.getSprite(),
                    false, false);
        }

        float shade = Math.min(1.0F, normal.x * normal.x * 0.6F + normal.z * normal.z * 0.8F
                + normal.y * normal.y * (normal.y > 0.0F ? 1.0F : 0.5F));
        int[] data = vertices.clone();
        for (int vertex = 0; vertex < 4; vertex++) {
            int at = vertex * IQuadTransformer.STRIDE + IQuadTransformer.COLOR;
            data[at] = darken(data[at], shade);
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), false, false);
    }

    private static int darken(int abgr, float shade) {
        int r = Math.round((abgr & 0xFF) * shade);
        int g = Math.round((abgr >> 8 & 0xFF) * shade);
        int b = Math.round((abgr >> 16 & 0xFF) * shade);
        return abgr & 0xFF000000 | b << 16 | g << 8 | r;
    }

    private static boolean onBoundary(Direction direction, Vector3f[] corners) {
        float plane = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0F : 0.0F;
        for (Vector3f corner : corners) {
            if (Math.abs(component(corner, direction.getAxis()) - plane) > EDGE) return false;
            for (Direction.Axis axis : Direction.Axis.values()) {
                if (axis == direction.getAxis()) continue;
                float value = component(corner, axis);
                if (value < -EDGE || value > 1.0F + EDGE) return false;
            }
        }
        return true;
    }

    private static float component(Vector3f vector, Direction.Axis axis) {
        return switch (axis) {
            case X -> vector.x;
            case Y -> vector.y;
            case Z -> vector.z;
        };
    }
}
