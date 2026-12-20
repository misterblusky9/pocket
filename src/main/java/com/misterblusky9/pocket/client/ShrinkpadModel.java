package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.block.ModBlocks;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class ShrinkpadModel extends CTModel {
    public static final CTSpriteShiftEntry SIDE = CTSpriteShifter.getCT(AllCTTypes.RECTANGLE,
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/shrinkpad/side"),
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/shrinkpad/side_connected"));
    private static final ResourceLocation INNER =
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/shrinkpad/shrinkpad");
    private static final ModelProperty<Boolean> GROWING = new ModelProperty<>();

    public static void init() {}

    public static void swap(ModelEvent.ModifyBakingResult event) {
        for (BlockState state : ModBlocks.SHRINKPAD.get().getStateDefinition().getPossibleStates()) {
            ModelResourceLocation location = BlockModelShaper.stateToModelLocation(state);
            BakedModel original = event.getModels().get(location);
            if (original != null) event.getModels().put(location, new ShrinkpadModel(new StableShading(original)));
        }
    }

    private ShrinkpadModel(BakedModel original) {
        super(original, new Sides());
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world, BlockPos pos,
                                                BlockState state, ModelData blockEntityData) {
        super.gatherModelData(builder, world, pos, state, blockEntityData);
        Boolean growing = world instanceof Level level && !(level instanceof ClientLevel)
                ? ShrinkpadField.growing(level, pos)
                : ShrinkpadField.glow(pos);
        if (growing != null) builder.with(GROWING, growing);
        return builder;
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                             @NotNull RandomSource rand, @NotNull ModelData extraData,
                                             @Nullable RenderType renderType) {
        List<BakedQuad> quads = super.getQuads(state, side, rand, extraData, renderType);
        Boolean growing = extraData.get(GROWING);
        if (growing == null) return quads;
        List<BakedQuad> glowing = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            if (LensGlow.port(quad)) glowing.add(LensGlow.port(quad, growing));
            else glowing.add(inner(quad) ? LensGlow.lit(quad, growing) : quad);
        }
        return glowing;
    }

    private static boolean inner(BakedQuad quad) {
        return quad.getDirection() != Direction.DOWN && LensGlow.on(quad, INNER);
    }

    private static final class Sides extends ConnectedTextureBehaviour.Base {
        @Override
        public @Nullable CTSpriteShiftEntry getShift(BlockState state, Direction direction,
                                                     @Nullable TextureAtlasSprite sprite) {
            return direction.getAxis().isHorizontal() ? SIDE : null;
        }

        @Override
        public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader, BlockPos pos,
                                  BlockPos otherPos, Direction face, @Nullable Direction primaryOffset,
                                  @Nullable Direction secondaryOffset) {
            return secondaryOffset == null
                    && super.connectsTo(state, other, reader, pos, otherPos, face, primaryOffset, secondaryOffset);
        }
    }
}
