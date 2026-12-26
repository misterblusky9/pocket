package com.misterblusky9.pocket.mixin;

import com.misterblusky9.pocket.fluid.OilLogging;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.RootsBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RootsBlock.class)
public abstract class OiledWarpedRootsMixin extends BushBlock {
    private OiledWarpedRootsMixin(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static BlockBehaviour.Properties pocket$glowInOil(BlockBehaviour.Properties properties) {
        return OilLogging.glowing(properties);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void pocket$startDry(BlockBehaviour.Properties properties, CallbackInfo ci) {
        this.registerDefaultState(OilLogging.with(this.defaultBlockState(), false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OilLogging.OILED);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return OilLogging.fluid(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction facing, BlockState facingState,
                                     LevelAccessor level, BlockPos pos, BlockPos facingPos) {
        OilLogging.flow(state, level, pos);
        return super.updateShape(state, facing, facingState, level, pos, facingPos);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return (Object) this == Blocks.WARPED_ROOTS ? OilLogging.placed(state, context) : state;
    }
}
