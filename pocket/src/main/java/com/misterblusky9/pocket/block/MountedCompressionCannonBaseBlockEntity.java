package com.misterblusky9.pocket.block;

import com.misterblusky9.pocket.block.MountedCompressionCannonBarrelBlock.Glow;
import com.misterblusky9.pocket.item.CompressionGunItem;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class MountedCompressionCannonBaseBlockEntity extends SmartBlockEntity {
    public static final float LIMIT_DIAL = 1.125F;
    public static final float FIRING_DIAL = 0.5F;
    public static final Vec3 DIAL_PIVOT = VecHelper.voxelSpace(0.56059D, 6.37066D, 9.6875D);
    public static final Vec3 GAUGE_NORMAL = new Vec3(-1.0D, 0.0D, 0.0D);

    public static final float LENS_DEPTH = 19.5F / 16.0F - 0.5F;
    public static final int LENS_IGNITE_TICKS = CompressionGunItem.SOURCE_IGNITE_TICKS;
    public static final int SWEEP_START_TICKS = LENS_IGNITE_TICKS + CompressionGunItem.SOURCE_HOLD_TICKS;
    public static final float SWEEP_BLOCKS_PER_TICK = 0.25F;

    private static final int FEED_TIMEOUT_TICKS = 2;

    private boolean fed;
    private float charge;
    private boolean firing;
    private boolean working;
    private boolean growing;
    private long fedAt = Long.MIN_VALUE;
    private final Set<BlockPos> litBarrels = new HashSet<>();

    public float dialState;
    public float prevDialState;

    public MountedCompressionCannonBaseBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public MountedCompressionCannonBaseBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.MOUNTED_COMPRESSION_CANNON_BASE.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public boolean isFiring() {
        return this.firing;
    }

    public boolean isFed() {
        return this.fed;
    }

    public static float sweepLength(int barrels) {
        return LENS_DEPTH + 0.5F + barrels;
    }

    public static float chargeTicks(int barrels) {
        return SWEEP_START_TICKS + sweepLength(barrels) / SWEEP_BLOCKS_PER_TICK;
    }

    public int barrelCount() {
        return this.level == null ? 0 : MountedCompressionCannonBaseBlock.barrels(this.level, this.worldPosition).size();
    }

    public float chargeProgress(float partialTicks) {
        return this.fed ? this.charge + partialTicks : 0.0F;
    }

    public boolean feed(boolean growing) {
        if (this.level == null) return false;
        this.fedAt = this.level.getGameTime();
        if (this.charge >= chargeTicks(barrelCount())) return true;
        setState(true, false, false, growing);
        return false;
    }

    public boolean isWorking() {
        return this.working;
    }

    public boolean isGrowing() {
        return this.growing;
    }

    public float dialTarget() {
        return this.working ? LIMIT_DIAL : this.firing ? FIRING_DIAL : 0.0F;
    }

    public void fed(boolean working, boolean growing) {
        if (this.level == null) return;
        this.fedAt = this.level.getGameTime();
        setState(true, true, working, growing);
    }

    public void previewState(boolean fed, boolean firing, boolean working, boolean growing) {
        if (this.level == null || !this.level.isClientSide) return;
        setState(fed || firing, firing, working, growing);
    }

    private void setState(boolean fed, boolean firing, boolean working, boolean growing) {
        if (fed == this.fed && firing == this.firing && working == this.working && growing == this.growing) return;
        this.fed = fed;
        this.firing = firing;
        this.working = working;
        this.growing = growing;
        sendData();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level == null) return;

        if (!this.level.isClientSide) {
            if (this.fedAt == Long.MIN_VALUE || this.level.getGameTime() - this.fedAt > FEED_TIMEOUT_TICKS) {
                setState(false, false, false, this.growing);
            }
            this.charge = this.fed ? this.charge + 1.0F : 0.0F;
            glowBarrels();
            return;
        }

        this.charge = this.fed ? this.charge + 1.0F : 0.0F;
        if (this.firing) this.charge = Math.max(this.charge, chargeTicks(barrelCount()));

        com.misterblusky9.pocket.client.SubspaceCompressorClient.cannon(this);
        this.prevDialState = this.dialState;
        this.dialState += (dialTarget() - this.dialState) * 0.125F;
        if (this.dialState > 1.0F && this.level.random.nextFloat() < 0.5F) {
            this.dialState -= (this.dialState - 1.0F) * this.level.random.nextFloat();
        }
    }

    private void glowBarrels() {
        List<BlockPos> run = MountedCompressionCannonBaseBlock.barrels(this.level, this.worldPosition);
        for (BlockPos lit : this.litBarrels) {
            if (!run.contains(lit)) MountedCompressionCannonBarrelBlock.glow(this.level, lit, Glow.OFF);
        }
        this.litBarrels.clear();
        Glow glow = !this.firing || run.isEmpty() ? Glow.OFF : this.growing ? Glow.GROW : Glow.SHRINK;
        MountedCompressionCannonBarrelBlock.glow(this.level, this.worldPosition, glow);
        for (BlockPos barrel : run) MountedCompressionCannonBarrelBlock.glow(this.level, barrel, glow);
        if (glow != Glow.OFF) this.litBarrels.addAll(run);
    }

    @Override
    public void destroy() {
        if (this.level != null && !this.level.isClientSide) {
            for (BlockPos lit : this.litBarrels) MountedCompressionCannonBarrelBlock.glow(this.level, lit, Glow.OFF);
            this.litBarrels.clear();
        }
        super.destroy();
    }

    public static float gaugeYaw(Direction facing) {
        return -((facing.toYRot() + 180.0F) % 360.0F);
    }

    public static Vec3 gaugeCentre(Direction facing) {
        Vector3f local = new Vector3f((float) DIAL_PIVOT.x - 0.5F, (float) DIAL_PIVOT.y - 0.5F, (float) DIAL_PIVOT.z - 0.5F);
        Axis.YP.rotationDegrees(gaugeYaw(facing)).transform(local);
        return new Vec3(local.x + 0.5F, local.y + 0.5F, local.z + 0.5F);
    }

    public static Direction gaugeFace(Direction facing) {
        return facing.getCounterClockWise();
    }

    @Override
    protected AABB createRenderBoundingBox() {
        BlockState state = getBlockState();
        AABB box = new AABB(this.worldPosition).inflate(0.5D);
        if (!state.hasProperty(MountedCompressionCannonBaseBlock.FACING)) return box;
        Vec3 forward = Vec3.atLowerCornerOf(state.getValue(MountedCompressionCannonBaseBlock.FACING).getNormal());
        return box.expandTowards(forward.scale(MountedCompressionCannonBaseBlock.MAX_BARRELS));
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("Fed", this.fed);
        tag.putBoolean("Firing", this.firing);
        tag.putBoolean("Working", this.working);
        tag.putBoolean("Growing", this.growing);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        this.fed = tag.getBoolean("Fed");
        this.firing = tag.getBoolean("Firing");
        this.working = tag.getBoolean("Working");
        this.growing = tag.getBoolean("Growing");
    }
}
