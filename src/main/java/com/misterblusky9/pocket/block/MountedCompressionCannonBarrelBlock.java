package com.misterblusky9.pocket.block;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllShapes;
import net.createmod.catnip.math.VoxelShaper;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Predicate;

public final class MountedCompressionCannonBarrelBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<MountedCompressionCannonBarrelBlock> CODEC =
            simpleCodec(MountedCompressionCannonBarrelBlock::new);
    public static final BooleanProperty NOSE = BooleanProperty.create("nose");
    public static final EnumProperty<Glow> GLOW = EnumProperty.create("glow", Glow.class);
    static final int PLACEMENT_HELPER = PlacementHelpers.register(new RunPlacement());

    private static final VoxelShaper NOSE_SHAPE = new AllShapes.Builder(Block.box(0, 0, 0, 16, 17, 4))
            .add(2, 3, 4, 14, 15, 16)
            .forHorizontal(Direction.NORTH);
    private static final VoxelShaper MIDDLE_SHAPE = new AllShapes.Builder(Block.box(2, 3, 0, 14, 15, 16))
            .forHorizontal(Direction.NORTH);

    public MountedCompressionCannonBarrelBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(NOSE, true).setValue(GLOW, Glow.OFF));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, NOSE, GLOW);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(NOSE) ? NOSE_SHAPE : MIDDLE_SHAPE).get(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = MountedCompressionCannonBaseBlock.placementFacing(context);
        BlockState ahead = context.getLevel().getBlockState(context.getClickedPos().relative(facing));
        return defaultBlockState().setValue(FACING, facing).setValue(NOSE, !continues(ahead, facing));
    }

    @Override
    protected BlockState updateShape(
            BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos
    ) {
        Direction facing = state.getValue(FACING);
        if (direction != facing) return state;
        boolean nose = !continues(neighbor, facing);
        return nose ? state.setValue(NOSE, true) : state.setValue(NOSE, false).setValue(GLOW, Glow.OFF);
    }

    public static void glow(Level level, BlockPos pos, Glow glow) {
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(GLOW) || state.getValue(GLOW) == glow) return;
        level.setBlock(pos, state.setValue(GLOW, glow), Block.UPDATE_CLIENTS);
    }

    public static boolean continues(BlockState state, Direction facing) {
        return state.getBlock() instanceof MountedCompressionCannonBarrelBlock
                && state.getValue(FACING) == facing;
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit
    ) {
        ItemInteractionResult placed = extendRun(stack, state, level, pos, player, hand, hit);
        return placed != null ? placed : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    static @Nullable ItemInteractionResult extendRun(
            ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit
    ) {
        IPlacementHelper helper = PlacementHelpers.get(PLACEMENT_HELPER);
        if (player.isShiftKeyDown() || !player.mayBuild() || !helper.matchesItem(stack)) return null;
        return helper.getOffset(player, level, state, pos, hit).placeInWorld(level, (BlockItem) stack.getItem(), player, hand, hit);
    }

    private static final class RunPlacement implements IPlacementHelper {
        @Override
        public Predicate<ItemStack> getItemPredicate() {
            return stack -> stack.getItem() instanceof BlockItem item
                    && item.getBlock() instanceof MountedCompressionCannonBarrelBlock;
        }

        @Override
        public Predicate<BlockState> getStatePredicate() {
            return MountedCompressionCannonBaseBlock::isCannonPart;
        }

        @Override
        public PlacementOffset getOffset(Player player, Level level, BlockState state, BlockPos pos, BlockHitResult ray) {
            Direction facing = state.getValue(FACING);
            int run = 0;
            if (state.getBlock() instanceof MountedCompressionCannonBarrelBlock) {
                BlockPos.MutableBlockPos back = pos.mutable();
                while (run <= MountedCompressionCannonBaseBlock.MAX_BARRELS
                        && continues(level.getBlockState(back), facing)) {
                    run++;
                    back.move(facing.getOpposite());
                }
            }
            BlockPos.MutableBlockPos end = pos.mutable();
            while (run <= MountedCompressionCannonBaseBlock.MAX_BARRELS
                    && continues(level.getBlockState(end.relative(facing)), facing)) {
                run++;
                end.move(facing);
            }
            BlockPos target = end.relative(facing);
            BlockPos.MutableBlockPos beyond = target.mutable().move(facing);
            int joined = 0;
            while (run + joined <= MountedCompressionCannonBaseBlock.MAX_BARRELS
                    && continues(level.getBlockState(beyond), facing)) {
                joined++;
                beyond.move(facing);
            }
            if (run + 1 + joined > MountedCompressionCannonBaseBlock.MAX_BARRELS) return PlacementOffset.fail();
            if (!level.getBlockState(target).canBeReplaced()) return PlacementOffset.fail();
            boolean nose = joined == 0;
            return PlacementOffset.success(target, placed -> placed.hasProperty(FACING)
                    ? placed.setValue(FACING, facing).setValue(NOSE, nose)
                    : placed);
        }
    }

    public enum Glow implements StringRepresentable {
        OFF, SHRINK, GROW;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
