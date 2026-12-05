package com.misterblusky9.pocket.block;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ShrinkrayControlsBlock extends HorizontalDirectionalBlock
        implements IBE<ShrinkrayControlsBlockEntity>, IWrenchable {
    public static final MapCodec<ShrinkrayControlsBlock> CODEC = simpleCodec(ShrinkrayControlsBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public ShrinkrayControlsBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, POWERED));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction horizontal = context.getHorizontalDirection();
        Player player = context.getPlayer();
        Direction facing = player != null && player.isShiftKeyDown() ? horizontal : horizontal.getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AllShapes.CONTRAPTION_CONTROLS.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AllShapes.CONTRAPTION_CONTROLS_COLLISION.get(state.getValue(FACING));
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit
    ) {
        if (player.isShiftKeyDown()) {
            return onBlockEntityUse(level, pos, controls -> {
                if (!controls.linked() || controls.isOn()) return InteractionResult.PASS;
                if (level.isClientSide()) com.misterblusky9.pocket.client.ShrinkrayControlsInput.openScreen(pos);
                return InteractionResult.SUCCESS;
            });
        }
        return onBlockEntityUse(level, pos, controls -> {
            if (level.isClientSide()) {
                if (!controls.isOn()) controls.pressButton();
            } else {
                controls.toggle();
            }
            return InteractionResult.SUCCESS;
        });
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        boolean powered = state.getValue(POWERED);
        IBE.onRemove(state, level, pos, newState);
        if (powered && !state.is(newState.getBlock())) updateNeighbours(level, pos, this);
    }

    static void updateNeighbours(Level level, BlockPos pos, Block block) {
        level.updateNeighborsAt(pos, block);
        for (Direction side : Direction.values()) level.updateNeighborsAt(pos.relative(side), block);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    public Class<ShrinkrayControlsBlockEntity> getBlockEntityClass() {
        return ShrinkrayControlsBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ShrinkrayControlsBlockEntity> getBlockEntityType() {
        return ModBlockEntities.SHRINKRAY_CONTROLS.get();
    }
}
