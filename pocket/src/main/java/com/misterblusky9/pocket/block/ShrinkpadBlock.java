package com.misterblusky9.pocket.block;

import com.misterblusky9.pocket.item.ModItems;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.DeferredSoundType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ShrinkpadBlock extends Block implements EntityBlock, SubspaceCompressorPeripheral, IWrenchable,
        SpecialBlockItemRequirement {
    public static final double TOP = 1.0D;
    public static final double FIELD_HEIGHT = 8.0D / 16.0D;
    private static final int MAX_FLOOR = 4096;
    private static final double LENS_PICK = 1.0E-4D;
    private static final float SOLID_SHADE = 0.2F;
    public static final String SILENCE_SOUND = "SilenceShrinkpadSound";
    private static final SoundType SILENCED_METAL = new DeferredSoundType(0.1F, 1.5F,
            () -> SoundEvents.METAL_BREAK, () -> SoundEvents.METAL_STEP, () -> SoundEvents.METAL_PLACE,
            () -> SoundEvents.METAL_HIT, () -> SoundEvents.METAL_FALL);

    public static final EnumProperty<Port> NORTH = EnumProperty.create("north", Port.class);
    public static final EnumProperty<Port> EAST = EnumProperty.create("east", Port.class);
    public static final EnumProperty<Port> SOUTH = EnumProperty.create("south", Port.class);
    public static final EnumProperty<Port> WEST = EnumProperty.create("west", Port.class);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final Map<Direction, EnumProperty<Port>> PORTS = new EnumMap<>(Map.of(
            Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH, Direction.WEST, WEST));
    private static final Map<Direction, VoxelShape> LENSES = new EnumMap<>(Map.of(
            Direction.NORTH, Block.box(3, 3, -5, 13, 13, 0),
            Direction.SOUTH, Block.box(3, 3, 16, 13, 13, 21),
            Direction.WEST, Block.box(-5, 3, 3, 0, 13, 13),
            Direction.EAST, Block.box(16, 3, 3, 21, 13, 13)));
    private static final Map<Direction, VoxelShape> SOCKETS = new EnumMap<>(Map.of(
            Direction.NORTH, Block.box(5, 5, -1, 11, 11, 0),
            Direction.SOUTH, Block.box(5, 5, 16, 11, 11, 17),
            Direction.WEST, Block.box(-1, 5, 5, 0, 11, 11),
            Direction.EAST, Block.box(16, 5, 5, 17, 11, 11)));
    private static final int PARTS = 3;
    private static final VoxelShape[] SHAPES = new VoxelShape[PARTS * PARTS * PARTS * PARTS];

    static {
        for (int index = 0; index < SHAPES.length; index++) {
            VoxelShape shape = Shapes.block();
            int code = index;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int part = code % PARTS;
                code /= PARTS;
                if (part == 1) shape = Shapes.or(shape, LENSES.get(side));
                else if (part == 2) shape = Shapes.or(shape, SOCKETS.get(side));
            }
            SHAPES[index] = shape.optimize();
        }
    }

    public enum Port implements StringRepresentable {
        NONE("none"),
        INPUT("input"),
        BLOCKED("blocked"),
        COVERED("covered");

        private final String name;

        Port(String name) {
            this.name = name;
        }

        @Override
        public @NotNull String getSerializedName() {
            return this.name;
        }
    }

    public ShrinkpadBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any();
        for (EnumProperty<Port> port : PORTS.values()) state = state.setValue(port, Port.NONE);
        state = state.setValue(LIT, false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, LIT);
    }

    public static EnumProperty<Port> port(Direction side) {
        return PORTS.get(side);
    }

    private static int shapeIndex(BlockState state) {
        int index = 0;
        int weight = 1;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Port port = state.getValue(port(side));
            index += weight * (port == Port.INPUT ? 1 : port == Port.NONE ? 2 : 0);
            weight *= PARTS;
        }
        return index;
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[shapeIndex(state)];
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                                    CollisionContext context) {
        return Shapes.block();
    }

    private static boolean lensed(Port port) {
        return port == Port.INPUT || port == Port.BLOCKED;
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity blockEntity) {
        int lenses = 0;
        for (EnumProperty<Port> port : PORTS.values()) {
            if (lensed(state.getValue(port))) lenses++;
        }
        ItemStack pad = new ItemStack(this);
        return new ItemRequirement(ItemRequirement.ItemUseType.CONSUME, lenses == 0
                ? List.of(pad)
                : List.of(pad, new ItemStack(ModItems.SHRINKPAD_LENS.get(), lenses)));
    }

    private static Port port(boolean lensed, boolean covered) {
        if (lensed) return covered ? Port.BLOCKED : Port.INPUT;
        return covered ? Port.COVERED : Port.NONE;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos neighbourPos = pos.relative(side);
            state = state.setValue(port(side), port(false, blocks(level, neighbourPos, level.getBlockState(neighbourPos), side)));
        }
        return state;
    }

    private static @Nullable Direction lensAt(Vec3 local) {
        if (local.z < -LENS_PICK) return Direction.NORTH;
        if (local.z > 1.0D + LENS_PICK) return Direction.SOUTH;
        if (local.x < -LENS_PICK) return Direction.WEST;
        if (local.x > 1.0D + LENS_PICK) return Direction.EAST;
        return null;
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        SoundType sound = super.getSoundType(state, level, pos, entity);
        return entity != null && entity.getPersistentData().contains(SILENCE_SOUND) ? SILENCED_METAL : sound;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return SOLID_SHADE;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction side) {
        return isPad(adjacent) || super.skipRendering(state, adjacent, side);
    }

    @Override
    protected @NotNull BlockState updateShape(BlockState state, Direction side, BlockState neighbour,
                                              LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (!side.getAxis().isHorizontal()) return state;
        return state.setValue(port(side), port(lensed(state.getValue(port(side))), blocks(level, neighbourPos, neighbour, side)));
    }

    private static boolean blocks(BlockGetter level, BlockPos neighbourPos, BlockState neighbour, Direction side) {
        VoxelShape shape = neighbour.getVisualShape(level, neighbourPos, CollisionContext.empty());
        if (shape.isEmpty()) return false;
        VoxelShape lens = LENSES.get(side).move(-side.getStepX(), 0.0D, -side.getStepZ());
        return Shapes.joinIsNotEmpty(shape, lens, BooleanOp.AND);
    }

    private static @Nullable Direction clickedLens(UseOnContext context) {
        return lensAt(context.getClickLocation().subtract(Vec3.atLowerCornerOf(context.getClickedPos())));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Direction side = clickedLens(context);
        if (side == null || state.getValue(port(side)) != Port.INPUT) return InteractionResult.PASS;
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos();
        level.setBlock(pos, state.setValue(port(side), Port.NONE), Block.UPDATE_ALL);
        Player player = context.getPlayer();
        ItemStack lens = new ItemStack(ModItems.SHRINKPAD_LENS.get());
        if (player == null) Block.popResourceFromFace(level, pos, side, lens);
        else if (!player.isCreative()) player.getInventory().placeItemBackInInventory(lens);
        IWrenchable.playRemoveSound(level, pos);
        return InteractionResult.SUCCESS;
    }

    public static InteractionResult fitLens(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!isPad(state)) return InteractionResult.PASS;
        Direction side = clickedLens(context);
        if (side == null || state.getValue(port(side)) != Port.NONE) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        level.setBlock(pos, state.setValue(port(side), Port.INPUT), Block.UPDATE_ALL);
        Player player = context.getPlayer();
        if (player == null || !player.isCreative()) context.getItemInHand().shrink(1);
        level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected @NotNull BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            turned = turned.setValue(port(rotation.rotate(side)), state.getValue(port(side)));
        }
        return turned;
    }

    @Override
    protected @NotNull BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            mirrored = mirrored.setValue(port(mirror.mirror(side)), state.getValue(port(side)));
        }
        return mirrored;
    }

    public static boolean isPad(BlockState state) {
        return state.getBlock() instanceof ShrinkpadBlock;
    }

    private static boolean isPad(BlockGetter level, BlockPos pos) {
        return isPad(level.getBlockState(pos));
    }

    public static @Nullable Set<BlockPos> floor(BlockGetter level, BlockPos start) {
        if (!isPad(level, start)) return null;
        Set<BlockPos> found = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        found.add(start.immutable());
        open.add(start.immutable());
        int minX = start.getX(), maxX = start.getX(), minZ = start.getZ(), maxZ = start.getZ();
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(side);
                if (found.contains(next) || !isPad(level, next)) continue;
                if (found.size() >= MAX_FLOOR) return null;
                found.add(next);
                open.add(next);
                minX = Math.min(minX, next.getX());
                maxX = Math.max(maxX, next.getX());
                minZ = Math.min(minZ, next.getZ());
                maxZ = Math.max(maxZ, next.getZ());
            }
        }
        long area = (long) (maxX - minX + 1) * (maxZ - minZ + 1);
        return area == found.size() ? found : null;
    }

    public static boolean intact(BlockGetter level, Set<BlockPos> floor) {
        for (BlockPos pad : floor) {
            if (!isPad(level, pad)) return false;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = pad.relative(side);
                if (!floor.contains(next) && isPad(level, next)) return false;
            }
        }
        return true;
    }

    public static AABB fieldBox(Set<BlockPos> floor) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos pad : floor) {
            minX = Math.min(minX, pad.getX());
            minY = Math.min(minY, pad.getY());
            minZ = Math.min(minZ, pad.getZ());
            maxX = Math.max(maxX, pad.getX());
            maxZ = Math.max(maxZ, pad.getZ());
        }
        return new AABB(minX, minY + TOP, minZ, maxX + 1, minY + TOP + FIELD_HEIGHT, maxZ + 1);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShrinkpadBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                           BlockEntityType<T> type) {
        return type == ModBlockEntities.SHRINKPAD.get()
                ? (tickLevel, pos, tickState, be) -> ShrinkpadBlockEntity.tick(tickLevel, pos, tickState, (ShrinkpadBlockEntity) be)
                : null;
    }

    @Override
    public boolean receivesBeam(BlockGetter level, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis().isHorizontal() && state.getValue(port(face)) == Port.INPUT;
    }

    @Override
    public @Nullable Direction lensFace(BlockState state, Vec3 local) {
        return lensAt(local);
    }
}
