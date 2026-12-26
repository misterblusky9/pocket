package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.ModBlocks;
import com.misterblusky9.pocket.block.MountedCompressionCannonBarrelBlock;
import com.misterblusky9.pocket.block.MountedCompressionCannonBarrelBlock.Glow;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class PortGlowModel {
    private PortGlowModel() {}

    public static void swap(ModelEvent.ModifyBakingResult event) {
        swap(event, ModBlocks.MOUNTED_COMPRESSION_CANNON_BARREL.get());
        swap(event, ModBlocks.PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BARREL.get());
        swap(event, ModBlocks.MOUNTED_COMPRESSION_CANNON_BASE.get());
        swap(event, ModBlocks.PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BASE.get());
        swap(event, ModBlocks.SUBSPACE_COMPRESSOR_CORE.get());
        swap(event, ModBlocks.PEARLESCENT_SUBSPACE_COMPRESSOR_CORE.get());
    }

    private static void swap(ModelEvent.ModifyBakingResult event, Block block) {
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            Glow glow = state.getValue(MountedCompressionCannonBarrelBlock.GLOW);
            ModelResourceLocation location = BlockModelShaper.stateToModelLocation(state);
            BakedModel original = event.getModels().get(location);
            if (original == null) continue;
            BakedModel stable = new StableShading(original);
            event.getModels().put(location, glow == Glow.OFF ? stable : new Lit(stable, glow == Glow.GROW));
        }
    }

    private static final class Lit extends BakedModelWrapper<BakedModel> {
        private final boolean growing;

        private Lit(BakedModel original, boolean growing) {
            super(original);
            this.growing = growing;
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                                 @NotNull RandomSource rand) {
            return light(super.getQuads(state, side, rand));
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                                 @NotNull RandomSource rand, @NotNull ModelData data,
                                                 @Nullable RenderType renderType) {
            return light(super.getQuads(state, side, rand, data, renderType));
        }

        private List<BakedQuad> light(List<BakedQuad> quads) {
            List<BakedQuad> out = new ArrayList<>(quads.size());
            for (BakedQuad quad : quads) out.add(LensGlow.port(quad) ? LensGlow.port(quad, this.growing) : quad);
            return out;
        }
    }
}
