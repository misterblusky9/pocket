package com.misterblusky9.pocket.mixin;

import com.misterblusky9.pocket.fluid.OilLogging;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.TwistingVinesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TwistingVinesBlock.class)
public abstract class OiledTwistingVinesMixin extends GrowingPlantHeadBlock {
    private OiledTwistingVinesMixin(BlockBehaviour.Properties properties, Direction growth, VoxelShape shape, boolean fluidTicks, double chance) {
        super(properties, growth, shape, fluidTicks, chance);
    }

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static BlockBehaviour.Properties pocket$glowInOil(BlockBehaviour.Properties properties) {
        return OilLogging.glowing(properties);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void pocket$startDry(BlockBehaviour.Properties properties, CallbackInfo ci) {
        this.registerDefaultState(OilLogging.glow(OilLogging.with(this.defaultBlockState(), false), false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OilLogging.OILED, OilLogging.GLOWING);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return OilLogging.fluid(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction facing, BlockState facingState,
                                     LevelAccessor level, BlockPos pos, BlockPos facingPos) {
        OilLogging.flow(state, level, pos);
        BlockState shaped = super.updateShape(state, facing, facingState, level, pos, facingPos);
        return facing.getAxis().isVertical() ? OilLogging.glowAlongVine(shaped, level, pos) : shaped;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return OilLogging.glowAlongVine(OilLogging.placed(super.getStateForPlacement(context), context),
                context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateBodyAfterConvertedFromHead(BlockState head, BlockState body) {
        return OilLogging.with(super.updateBodyAfterConvertedFromHead(head, body), OilLogging.oiled(head));
    }

    @Override
    protected BlockState getGrowIntoState(BlockState state, RandomSource random) {
        return OilLogging.grown(state, super.getGrowIntoState(state, random));
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        super.performBonemeal(level, random, pos, OilLogging.grown(state, state));
    }
}
