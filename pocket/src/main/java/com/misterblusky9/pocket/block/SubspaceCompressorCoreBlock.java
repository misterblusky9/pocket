package com.misterblusky9.pocket.block;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.fluid.FluidHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

public final class SubspaceCompressorCoreBlock extends HorizontalKineticBlock
        implements IBE<SubspaceCompressorCoreBlockEntity> {
    public static final MapCodec<SubspaceCompressorCoreBlock> CODEC =
            simpleCodec(SubspaceCompressorCoreBlock::new);

    private static final VoxelShaper SHAPE = new AllShapes.Builder(Block.box(0, 0, 0, 16, 16, 16))
            .add(3, 3, -7, 13, 13, 0)
            .forHorizontal(Direction.NORTH);

    public SubspaceCompressorCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(HORIZONTAL_FACING, Direction.NORTH)
                .setValue(MountedCompressionCannonBarrelBlock.GLOW, MountedCompressionCannonBarrelBlock.Glow.OFF));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MountedCompressionCannonBarrelBlock.GLOW);
        super.createBlockStateDefinition(builder);
    }

    @Override
    protected MapCodec<? extends KineticBlock> codec() {
        return CODEC;
    }

    public static Direction facing(BlockState state) {
        return state.getValue(HORIZONTAL_FACING);
    }

    public static Direction fuelInputFace(BlockState state) {
        return facing(state).getOpposite();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(facing(state));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction looking = context.getHorizontalDirection();
        Player player = context.getPlayer();
        boolean sneaking = player != null && player.isShiftKeyDown();
        return defaultBlockState().setValue(HORIZONTAL_FACING, sneaking ? looking : looking.getOpposite());
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == getRotationAxis(state);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return facing(state).getClockWise().getAxis();
    }

    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        return oldState.getBlock() == newState.getBlock() && facing(oldState) == facing(newState);
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit
    ) {
        if (FluidUtil.getFluidHandler(stack).isEmpty()) {
            if (level.getBlockEntity(pos) instanceof SubspaceCompressorCoreBlockEntity core
                    && FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, core)) {
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!(level.getBlockEntity(pos) instanceof SubspaceCompressorCoreBlockEntity core)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        IFluidHandler tank = core.fuelTank();
        if (tank == null || !FluidUtil.interactWithFluidHandler(player, hand, tank)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public Class<SubspaceCompressorCoreBlockEntity> getBlockEntityClass() {
        return SubspaceCompressorCoreBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SubspaceCompressorCoreBlockEntity> getBlockEntityType() {
        return ModBlockEntities.SUBSPACE_COMPRESSOR_CORE.get();
    }
}
