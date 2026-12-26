package com.misterblusky9.pocket.fluid;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.mixin.BlockGlowAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;
import java.util.function.ToIntFunction;

public final class OilLogging {
    public static final BooleanProperty OILED = BooleanProperty.create("warped_oil");
    public static final BooleanProperty GLOWING = BooleanProperty.create("warped_oil_glow");
    public static final int LIGHT = 7;

    private static final DeferredHolder<Fluid, Fluid> OIL = DeferredHolder.create(
            Registries.FLUID, ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "warped_oil"));

    private OilLogging() {}

    static void refreshFluidStates() {
        for (Block block : List.of(Blocks.TWISTING_VINES, Blocks.TWISTING_VINES_PLANT, Blocks.WARPED_ROOTS, Blocks.CRIMSON_ROOTS)) {
            block.getStateDefinition().getPossibleStates().forEach(BlockBehaviour.BlockStateBase::initCache);
        }
    }

    public static BlockBehaviour.Properties glowing(BlockBehaviour.Properties properties) {
        BlockGlowAccessor dry = (BlockGlowAccessor) properties;
        ToIntFunction<BlockState> light = dry.pocket$lightEmission();
        BlockBehaviour.StatePredicate emissive = dry.pocket$emissiveRendering();
        return properties
                .lightLevel(state -> oiled(state) ? LIGHT : light.applyAsInt(state))
                .emissiveRendering((state, level, pos) -> glows(state) || emissive.test(state, level, pos));
    }

    public static boolean oiled(BlockState state) {
        return state.hasProperty(OILED) && state.getValue(OILED);
    }

    public static boolean glows(BlockState state) {
        return oiled(state) || state.hasProperty(GLOWING) && state.getValue(GLOWING);
    }

    public static BlockState glow(BlockState state, boolean glowing) {
        return state != null && state.hasProperty(GLOWING) ? state.setValue(GLOWING, glowing) : state;
    }

    public static BlockState grown(BlockState from, BlockState to) {
        return glow(with(to, false), glows(from));
    }

    public static BlockState glowAlongVine(BlockState state, LevelAccessor level, BlockPos pos) {
        if (state == null || !state.hasProperty(GLOWING)) return state;
        return glow(state, oiled(state) || oilAlong(level, pos, Direction.DOWN) || oilAlong(level, pos, Direction.UP));
    }

    private static boolean oilAlong(LevelAccessor level, BlockPos from, Direction direction) {
        BlockPos.MutableBlockPos pos = from.mutable().move(direction);
        BlockState state = level.getBlockState(pos);
        while (state.hasProperty(GLOWING)) {
            if (oiled(state)) return true;
            state = level.getBlockState(pos.move(direction));
        }
        return false;
    }

    public static BlockState with(BlockState state, boolean oiled) {
        return state != null && state.hasProperty(OILED) ? state.setValue(OILED, oiled) : state;
    }

    public static BlockState placed(BlockState state, BlockPlaceContext context) {
        FluidState there = context.getLevel().getFluidState(context.getClickedPos());
        return with(state, OIL.isBound() && there.isSource() && there.is(OIL.get()));
    }

    public static FluidState fluid(BlockState state) {
        return oiled(state) && OIL.isBound() ? OIL.get().defaultFluidState() : Fluids.EMPTY.defaultFluidState();
    }

    public static void flow(BlockState state, LevelAccessor level, BlockPos pos) {
        if (oiled(state) && OIL.isBound()) level.scheduleTick(pos, OIL.get(), OIL.get().getTickDelay(level));
    }
}
