package com.misterblusky9.pocket.block;

import com.misterblusky9.pocket.client.CompressionBeamRenderer;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllShapes;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.math.VecHelper;
import net.createmod.catnip.math.VoxelShaper;
import net.createmod.catnip.theme.Color;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class MountedCompressionCannonBaseBlock extends HorizontalDirectionalBlock
        implements SubspaceCompressorPeripheral, IBE<MountedCompressionCannonBaseBlockEntity> {
    public static final MapCodec<MountedCompressionCannonBaseBlock> CODEC =
            simpleCodec(MountedCompressionCannonBaseBlock::new);
    public static final int MAX_BARRELS = 5;

    private static final double GAUGE_PARTICLE_LIFT = 1.0D / 16.0D;
    private static final double GAUGE_PARTICLE_RADIUS = 4.0D / 16.0D;
    private static final double LENS_PICK = 1.0E-4D;

    private static final VoxelShaper SHAPE = new AllShapes.Builder(Block.box(1, 0, 0, 15, 16, 16))
            .add(3, 3, 16, 13, 13, 21)
            .forHorizontal(Direction.NORTH);

    public MountedCompressionCannonBaseBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(MountedCompressionCannonBarrelBlock.GLOW, MountedCompressionCannonBarrelBlock.Glow.OFF));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MountedCompressionCannonBarrelBlock.GLOW);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, placementFacing(context));
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit
    ) {
        ItemInteractionResult placed = MountedCompressionCannonBarrelBlock.extendRun(stack, state, level, pos, player, hand, hit);
        return placed != null ? placed : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public boolean receivesBeam(BlockGetter level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getOpposite() && muzzle(level, pos) != null;
    }

    @Override
    public @Nullable Direction lensFace(BlockState state, Vec3 local) {
        Direction rear = state.getValue(FACING).getOpposite();
        double along = local.get(rear.getAxis());
        double out = rear.getAxisDirection() == Direction.AxisDirection.POSITIVE ? along - 1.0D : -along;
        return out > LENS_PICK ? rear : null;
    }

    public static boolean isCannonPart(BlockState state) {
        return state.getBlock() instanceof MountedCompressionCannonBaseBlock
                || state.getBlock() instanceof MountedCompressionCannonBarrelBlock;
    }

    public static Direction placementFacing(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face.getAxis().isHorizontal()) {
            BlockState against = context.getLevel().getBlockState(context.getClickedPos().relative(face.getOpposite()));
            if (isCannonPart(against)) {
                Direction facing = against.getValue(FACING);
                if (facing.getAxis() == face.getAxis()) return facing;
            }
        }
        Direction looking = context.getHorizontalDirection();
        Player player = context.getPlayer();
        boolean sneaking = player != null && player.isShiftKeyDown();
        return sneaking ? looking : looking.getOpposite();
    }

    public static List<BlockPos> barrels(BlockGetter level, BlockPos base) {
        BlockState state = level.getBlockState(base);
        if (!(state.getBlock() instanceof MountedCompressionCannonBaseBlock)) return List.of();
        Direction facing = state.getValue(FACING);
        BlockPos.MutableBlockPos cursor = base.mutable();
        List<BlockPos> run = new ArrayList<>();
        for (int i = 0; i <= MAX_BARRELS; i++) {
            cursor.move(facing);
            if (!MountedCompressionCannonBarrelBlock.continues(level.getBlockState(cursor), facing)) return run;
            run.add(cursor.immutable());
        }
        return List.of();
    }

    public static @Nullable BlockPos muzzle(BlockGetter level, BlockPos base) {
        BlockState state = level.getBlockState(base);
        if (!(state.getBlock() instanceof MountedCompressionCannonBaseBlock)) return null;
        Direction facing = state.getValue(FACING);
        BlockPos.MutableBlockPos cursor = base.mutable();
        BlockPos muzzle = null;
        for (int i = 0; i <= MAX_BARRELS; i++) {
            cursor.move(facing);
            if (!MountedCompressionCannonBarrelBlock.continues(level.getBlockState(cursor), facing)) return muzzle;
            muzzle = cursor.immutable();
        }
        return null;
    }

    @Override
    public Class<MountedCompressionCannonBaseBlockEntity> getBlockEntityClass() {
        return MountedCompressionCannonBaseBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MountedCompressionCannonBaseBlockEntity> getBlockEntityType() {
        return ModBlockEntities.MOUNTED_COMPRESSION_CANNON_BASE.get();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof MountedCompressionCannonBaseBlockEntity base)) return;
        float dialTarget = base.dialTarget();
        if (dialTarget == 0.0F) return;

        Direction facing = state.getValue(FACING);
        Direction face = MountedCompressionCannonBaseBlockEntity.gaugeFace(facing);
        Vec3 faceVec = Vec3.atLowerCornerOf(face.getNormal());
        Vec3 positiveFaceVec = Vec3.atLowerCornerOf(Direction.get(Direction.AxisDirection.POSITIVE, face.getAxis()).getNormal());
        Vec3 centre = Vec3.atLowerCornerOf(pos)
                .add(MountedCompressionCannonBaseBlockEntity.gaugeCentre(facing))
                .add(faceVec.scale(GAUGE_PARTICLE_LIFT));
        Vector3f rgb = new Color(base.isGrowing() ? CompressionBeamRenderer.GROW_COLOUR : CompressionBeamRenderer.SHRINK_COLOUR).asVectorF();
        int particleCount = dialTarget > 1.0F ? 4 : 1;
        if (particleCount == 1 && random.nextFloat() > 1.0F / 4.0F) return;

        for (int i = 0; i < particleCount; i++) {
            Vec3 mul = VecHelper.offsetRandomly(Vec3.ZERO, random, 0.25F)
                    .multiply(new Vec3(1.0D, 1.0D, 1.0D).subtract(positiveFaceVec))
                    .normalize()
                    .scale(GAUGE_PARTICLE_RADIUS);
            Vec3 offset = centre.add(mul);
            level.addParticle(new DustParticleOptions(rgb, 1.0F), offset.x, offset.y, offset.z, mul.x, mul.y, mul.z);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        IBE.onRemove(state, level, pos, newState);
    }

    public static UUID sourceId(Level level, BlockPos pos) {
        return UUID.nameUUIDFromBytes(("pocket:mounted_compression_cannon_base/"
                + level.dimension().location() + "/" + pos.asLong()).getBytes(StandardCharsets.UTF_8));
    }
}
