package com.misterblusky9.pocket.block;

import com.misterblusky9.pocket.compression.BeamSession;
import com.misterblusky9.pocket.compression.LensFeed;
import com.misterblusky9.pocket.compression.MachineBeamDriver;
import com.misterblusky9.pocket.compression.ShrinkpadFieldDriver;
import com.misterblusky9.pocket.compression.WideBeam;
import com.misterblusky9.pocket.config.DeviceRanges;
import com.misterblusky9.pocket.item.CompressionGunItem;
import com.misterblusky9.pocket.item.CreativeShrinkRayItem;
import com.misterblusky9.pocket.item.ShrinkrayFuel;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import com.simibubi.create.content.fluids.tank.CreativeFluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import dev.simulated_team.simulated.content.blocks.lasers.LaserBehaviour;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class SubspaceCompressorCoreBlockEntity extends KineticBlockEntity
        implements MachineBeamDriver.Host {
    public static final int TANK_CAPACITY = 2000;
    public static final float BEAM_STEP = 1.0F;
    public static final float SPOOL_TICKS = CompressionGunItem.CHARGE_TICKS;
    public static final float SPOOL_STEP_RPM = 64.0F;
    public static final int SPOOL_STEPS = 4;
    public static final float MAX_BEAM_LENGTH = BEAM_STEP * SPOOL_STEPS;
    public static final double MUZZLE = 15.0D / 16.0D;
    public static final double BEAM_RADIUS = 0.25D * Math.sqrt(2.0D);

    private static final int LEVITITE_PER_TICK = 5;
    private static final int ACQUIRE_SLOWDOWN = 1;
    private static final double TRANSITION_SPEED_FACTOR = 0.7D;
    public static final int MODE_SWITCH_PAUSE_TICKS = 4;

    private final MachineBeamDriver driver = new MachineBeamDriver(this);
    private final ShrinkpadFieldDriver padField = new ShrinkpadFieldDriver(this);
    private final LensFeed cannonFeed = new LensFeed(this);

    private SmartFluidTankBehaviour tank;
    private WideBeam.@Nullable Trace trace;

    private ShrinkrayFuel burning = ShrinkrayFuel.LEVITITE_BLEND;
    private boolean spooling;
    private float spoolProgress;
    private CompressorMode lastMode = CompressorMode.SHRINK;
    private @Nullable CompressorMode lockedMode;
    private int switchPause;
    private CompressorMode drivenMode;
    private double commandedScale = Double.NaN;
    private byte commandedDirection;
    private CreativeShrinkRayItem.TargetingMode commandedTargeting = CreativeShrinkRayItem.TargetingMode.BOTH;
    private float previewReach = Float.NaN;

    public SubspaceCompressorCoreBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public SubspaceCompressorCoreBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.SUBSPACE_COMPRESSOR_CORE.get(), pos, state);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                ModBlockEntities.SUBSPACE_COMPRESSOR_CORE.get(),
                (be, side) -> side == null || side == SubspaceCompressorCoreBlock.fuelInputFace(be.getBlockState())
                        ? be.tank.getCapability()
                        : null
        );
    }

    public static int speedSteps(float speed) {
        return Math.min(Mth.floor(Math.abs(speed) / SPOOL_STEP_RPM), SPOOL_STEPS);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);

        this.tank = SmartFluidTankBehaviour.single(this, TANK_CAPACITY);
        this.tank.getPrimaryHandler().setValidator(ShrinkrayFuel::accepts);
        this.tank.forbidExtraction();
        behaviours.add(this.tank);
    }

    public Direction facing() {
        BlockState state = getBlockState();
        return state.getBlock() instanceof SubspaceCompressorCoreBlock
                ? SubspaceCompressorCoreBlock.facing(state)
                : Direction.NORTH;
    }

    public CompressorMode mode() {
        CompressorMode spun = spunMode();
        return this.lockedMode != null ? this.lockedMode : spun;
    }

    private CompressorMode spunMode() {
        float speed = getSpeed();
        if (speed != 0.0F) {
            float rightSideSpin = speed * facing().getCounterClockWise().getAxisDirection().getStep();
            this.lastMode = rightSideSpin < 0.0F ? CompressorMode.SHRINK : CompressorMode.GROW;
        }
        return this.lastMode;
    }

    public boolean isTurning() {
        return getSpeed() != 0.0F;
    }

    public boolean isSpooling() {
        return this.spooling;
    }

    public float spoolProgress(float partialTicks) {
        if (!this.spooling) return 0.0F;
        return isSpeedRequirementFulfilled() ? this.spoolProgress + partialTicks : this.spoolProgress;
    }

    public boolean isBeaming() {
        return this.spooling && this.spoolProgress >= SPOOL_TICKS;
    }

    @Override
    public @Nullable LaserBehaviour laser() {
        return null;
    }

    @Override
    public WideBeam.@Nullable Trace wideBeam() {
        return this.trace;
    }

    public WideBeam.@Nullable Trace trace() {
        return this.trace;
    }

    @Override
    public Couple<Vec3> beam() {
        Vec3 normal = Vec3.atLowerCornerOf(facing().getNormal());
        Vec3 start = Vec3.atCenterOf(this.worldPosition).add(normal.scale(MUZZLE));
        return Couple.create(start, start.add(normal.scale(beamLength())));
    }

    @Override
    public float beamLength() {
        return BEAM_STEP * Math.max(1, speedSteps(getSpeed()));
    }

    public @Nullable IFluidHandler fuelTank() {
        return this.tank == null ? null : this.tank.getCapability();
    }

    @Override
    public boolean isSpeedRequirementFulfilled() {
        return speedSteps(getSpeed()) > 0;
    }

    public boolean hasFuel() {
        return this.tank != null && this.tank.getPrimaryHandler().getFluidAmount() > 0;
    }

    public @Nullable ShrinkrayFuel storedFuel() {
        return this.tank == null ? null : ShrinkrayFuel.of(this.tank.getPrimaryHandler().getFluid());
    }

    @Override
    public void tick() {
        if (this.level == null) return;

        boolean spinning = isSpeedRequirementFulfilled();

        if (!this.level.isClientSide) {
            if (isTurning()) pump();
            if (this.lockedMode != null && spunMode() != this.lockedMode) {
                this.lockedMode = null;
                this.switchPause = MODE_SWITCH_PAUSE_TICKS;
                sendData();
            }
            if (this.switchPause > 0) this.switchPause--;
            boolean spool = this.switchPause == 0 && spinning && hasFuel() && triggered();
            if (spool) {
                FluidStack drained = this.tank.getPrimaryHandler().drain(
                        LEVITITE_PER_TICK, IFluidHandler.FluidAction.EXECUTE);
                ShrinkrayFuel fuel = ShrinkrayFuel.of(drained);
                if (fuel == null) spool = false;
                else this.burning = fuel;
            }
            if (spool != this.spooling) {
                this.spooling = spool;
                this.spoolProgress = 0.0F;
                sendData();
            }
        }

        if (!this.spooling) this.spoolProgress = 0.0F;
        else if (spinning) this.spoolProgress += 1.0F;

        if (!this.level.isClientSide) lockMode();

        this.trace = isBeaming() ? castBeam() : null;

        super.tick();

        if (this.level instanceof ServerLevel serverLevel) {
            driveBeams(serverLevel);
            MountedCompressionCannonBarrelBlock.glow(serverLevel, this.worldPosition, !isBeaming()
                    ? MountedCompressionCannonBarrelBlock.Glow.OFF
                    : beamGrowing() ? MountedCompressionCannonBarrelBlock.Glow.GROW : MountedCompressionCannonBarrelBlock.Glow.SHRINK);
        } else com.misterblusky9.pocket.client.SubspaceCompressorClient.tick(this);
    }

    private void lockMode() {
        CompressorMode lock = this.spooling && this.spoolProgress >= CompressionGunItem.SPIN_UP_TICKS
                ? this.lockedMode != null ? this.lockedMode : spunMode()
                : null;
        if (lock == this.lockedMode) return;
        this.lockedMode = lock;
        sendData();
    }

    private void pump() {
        IFluidHandler own = this.tank.getPrimaryHandler();
        int need = TANK_CAPACITY / 2 - own.getFluidInTank(0).getAmount();
        if (need <= 0) return;

        Direction back = SubspaceCompressorCoreBlock.fuelInputFace(getBlockState());
        BlockPos behind = this.worldPosition.relative(back);
        if (!this.level.isLoaded(behind)) return;
        if (!(this.level.getBlockEntity(behind) instanceof CreativeFluidTankBlockEntity)) return;
        IFluidHandler source = this.level.getCapability(Capabilities.FluidHandler.BLOCK, behind, back.getOpposite());
        if (source == null) return;

        for (int i = 0; i < source.getTanks() && need > 0; i++) {
            FluidStack stored = source.getFluidInTank(i);
            if (!ShrinkrayFuel.accepts(stored)) continue;
            FluidStack offered = source.drain(stored.copyWithAmount(need), IFluidHandler.FluidAction.SIMULATE);
            if (!FluidStack.isSameFluidSameComponents(offered, stored)) continue;
            int accepted = own.fill(offered, IFluidHandler.FluidAction.SIMULATE);
            if (accepted <= 0) continue;
            FluidStack drained = source.drain(stored.copyWithAmount(accepted), IFluidHandler.FluidAction.EXECUTE);
            if (!FluidStack.isSameFluidSameComponents(drained, stored)) continue;
            need -= own.fill(drained.copyWithAmount(Math.min(drained.getAmount(), accepted)), IFluidHandler.FluidAction.EXECUTE);
        }
    }

    private WideBeam.Trace castBeam() {
        Couple<Vec3> beam = beam();
        Vec3 direction = Vec3.atLowerCornerOf(facing().getNormal());
        return WideBeam.cast(this.level, this.worldPosition, beam.getFirst(), direction, beamLength(), BEAM_RADIUS);
    }

    private void driveBeams(ServerLevel level) {
        CompressorMode mode = mode();
        if (mode != this.drivenMode) {
            clearBeams();
            this.drivenMode = mode;
        }

        boolean beaming = isBeaming() && !abutsCannon();
        BlockPos fed = beaming ? fedPeripheral() : null;

        if (beaming && fed == null) this.driver.tick(level);
        else this.driver.clearTarget(true);

        this.padField.tick(level, fed);
        syncDirection();

        if (fed != null && level.getBlockState(fed).getBlock() instanceof MountedCompressionCannonBaseBlock) {
            this.cannonFeed.tick(level, this.trace.feed());
        } else {
            this.cannonFeed.clear();
        }
    }

    private void syncDirection() {
        byte direction = Double.isNaN(this.commandedScale) ? 0 : (byte) (commandedGrowing() ? 2 : 1);
        if (direction == this.commandedDirection) return;
        this.commandedDirection = direction;
        sendData();
    }

    private boolean commandedGrowing() {
        if (this.driver.hasTarget()) return this.driver.isGrowing();
        Boolean pads = this.padField.growing();
        if (pads != null) return pads;
        return this.commandedScale > ScaleBounds.FULL;
    }

    @Override
    public boolean beamGrowing() {
        return this.commandedDirection == 0 ? mode().isGrowing() : this.commandedDirection == 2;
    }

    private void clearBeams() {
        this.driver.clearTarget(true);
        this.cannonFeed.clear();
        this.padField.clear();
    }

    private boolean abutsCannon() {
        return this.level != null && this.level.getBlockState(this.worldPosition.relative(facing())).getBlock()
                instanceof MountedCompressionCannonBaseBlock;
    }

    public @Nullable BlockPos fedPeripheral() {
        if (this.level == null || this.trace == null || !isBeaming() || abutsCannon()) return null;
        BlockHitResult hit = this.trace.feed();
        if (hit == null || hit.getType() == HitResult.Type.MISS) return null;
        BlockState state = this.level.getBlockState(hit.getBlockPos());
        return state.getBlock() instanceof SubspaceCompressorPeripheral peripheral
                && peripheral.receivesBeam(this.level, hit.getBlockPos(), state, hit.getDirection())
                ? hit.getBlockPos()
                : null;
    }

    @Override
    public void invalidate() {
        if (this.level != null && this.level.isClientSide) {
            com.misterblusky9.pocket.client.SubspaceCompressorClient.removed(this);
        }
        super.invalidate();
    }

    @Override
    public AABB getRenderBoundingBox() {
        Vec3 normal = Vec3.atLowerCornerOf(facing().getNormal());
        return new AABB(this.worldPosition).inflate(0.5D).expandTowards(normal.scale(MAX_BEAM_LENGTH + MUZZLE));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        if (this.tank != null) containedFluidTooltip(tooltip, isPlayerSneaking, this.tank.getCapability());
        return true;
    }

    @Override
    public @Nullable Level hostLevel() {
        return this.level;
    }

    @Override
    public BlockPos hostPos() {
        return this.worldPosition;
    }

    @Override
    public double goalScale() {
        return this.burning.clamp(wantedScale());
    }

    @Override
    public double wantedScale() {
        if (!Double.isNaN(this.commandedScale)) return this.commandedScale;
        return mode().isGrowing() ? range().max() : range().min();
    }

    private boolean triggered() {
        return !Double.isNaN(this.commandedScale) || this.level.hasNeighborSignal(this.worldPosition);
    }

    public void command(double scale, CreativeShrinkRayItem.TargetingMode targeting) {
        if (!ScaleBounds.isValid(scale)) return;
        this.commandedScale = range().clamp(scale);
        this.commandedTargeting = targeting == null ? CreativeShrinkRayItem.TargetingMode.BOTH : targeting;
        setChanged();
    }

    @Override
    public boolean targetsContraptions() {
        return Double.isNaN(this.commandedScale) || this.commandedTargeting.allowsContraptions();
    }

    @Override
    public boolean targetsEntities() {
        return Double.isNaN(this.commandedScale) || this.commandedTargeting.allowsEntities();
    }

    public void previewFiring(boolean firing, @Nullable Boolean growing) {
        if (this.level == null || !this.level.isClientSide) return;
        if (firing != this.spooling) this.spoolProgress = 0.0F;
        this.spooling = firing;
        this.commandedDirection = growing == null ? 0 : (byte) (growing ? 2 : 1);
    }

    public void previewReach(float reach) {
        if (this.level == null || !this.level.isClientSide) return;
        this.previewReach = reach;
    }

    public float previewReach() {
        return this.previewReach;
    }

    public boolean isCommanded() {
        return !Double.isNaN(this.commandedScale);
    }

    public void release() {
        if (Double.isNaN(this.commandedScale)) return;
        this.commandedScale = Double.NaN;
        this.commandedTargeting = CreativeShrinkRayItem.TargetingMode.BOTH;
        setChanged();
    }

    @Override
    public ScaleBounds bounds() {
        return fuelled(range());
    }

    @Override
    public ScaleBounds fuelled(ScaleBounds range) {
        return this.burning.within(range);
    }

    private static ScaleBounds range() {
        return DeviceRanges.of(DeviceRanges.Device.BLOCK_SHRINKRAYS);
    }

    @Override
    public double transitionTicks() {
        return Pym.resize().defaultTransitionTicks() / TRANSITION_SPEED_FACTOR;
    }

    @Override
    public BeamSession.Pace pace() {
        return BeamSession.Pace.COMPRESSOR_CORE;
    }

    @Override
    public int acquireSlowdown() {
        return ACQUIRE_SLOWDOWN;
    }

    @Override
    public boolean hostRemoved() {
        return isRemoved();
    }

    @Override
    public void remove() {
        clearBeams();
        super.remove();
    }

    @Override
    public void destroy() {
        clearBeams();
        super.destroy();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (clientPacket) {
            tag.putBoolean("Spooling", this.spooling);
            tag.putByte("CommandedDirection", this.commandedDirection);
            if (this.lockedMode != null) tag.putByte("LockedMode", (byte) this.lockedMode.ordinal());
        }
        else if (!Double.isNaN(this.commandedScale)) {
            tag.putDouble("CommandedScale", this.commandedScale);
            tag.putInt("CommandedTargeting", this.commandedTargeting.ordinal());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket) {
            this.commandedScale = tag.contains("CommandedScale") ? tag.getDouble("CommandedScale") : Double.NaN;
            this.commandedTargeting = CreativeShrinkRayItem.TargetingMode.byId(tag.getInt("CommandedTargeting"));
            return;
        }
        this.commandedDirection = tag.getByte("CommandedDirection");
        this.lockedMode = tag.contains("LockedMode") ? CompressorMode.values()[tag.getByte("LockedMode")] : null;
        boolean spool = tag.getBoolean("Spooling");
        if (spool != this.spooling) this.spoolProgress = 0.0F;
        this.spooling = spool;
    }
}
