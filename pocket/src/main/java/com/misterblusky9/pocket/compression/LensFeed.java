package com.misterblusky9.pocket.compression;

import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlock;
import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlockEntity;
import com.misterblusky9.pocket.block.ShrinkpadBlock;
import com.misterblusky9.pocket.config.DeviceRanges;
import com.misterblusky9.pym.api.ScaleBounds;
import dev.simulated_team.simulated.content.blocks.lasers.LaserBehaviour;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class LensFeed {
    private static final int MAX_CHAIN = 16;
    private static final double MUZZLE = 0.501D;
    private static final Map<Key, Cannon> CANNONS = new HashMap<>();

    private final MachineBeamDriver.Host source;
    private final ShrinkpadFieldDriver pads;
    private @Nullable Cannon cannon;

    public LensFeed(MachineBeamDriver.Host source) {
        this.source = source;
        this.pads = new ShrinkpadFieldDriver(source, true);
    }

    public void tick(ServerLevel level, @Nullable BlockHitResult fed) {
        tick(level, fed, new HashSet<>());
    }

    public void tick(ServerLevel level, @Nullable BlockHitResult hit, Set<BlockPos> upstream) {
        BlockPos fed = hit == null ? null : hit.getBlockPos().immutable();
        if (fed != null && (upstream.size() >= MAX_CHAIN || !upstream.add(fed))) fed = null;
        BlockState state = fed == null ? null : level.getBlockState(fed);

        boolean pad = state != null && ShrinkpadBlock.isPad(state);
        this.pads.tick(level, pad ? fed : null);

        BlockPos muzzle = state != null && state.getBlock() instanceof MountedCompressionCannonBaseBlock
                ? MountedCompressionCannonBaseBlock.muzzle(level, fed)
                : null;
        if (muzzle == null) {
            leave();
            return;
        }
        Cannon shared = CANNONS.computeIfAbsent(new Key(level.dimension(), fed), Cannon::new);
        if (shared != this.cannon) {
            leave();
            this.cannon = shared;
        }
        shared.feed(this, level, muzzle, upstream);
    }

    public boolean working() {
        return this.pads.working() || (this.cannon != null && this.cannon.working());
    }

    public void clear() {
        this.pads.clear();
        leave();
    }

    private void leave() {
        Cannon old = this.cannon;
        this.cannon = null;
        if (old != null && old.merged.leave(this)) {
            old.clear();
            CANNONS.remove(old.key, old);
        }
    }

    private record Key(ResourceKey<Level> dimension, BlockPos base) {}

    private static final class Cannon {
        private final Key key;
        private final MergedFeed merged = new MergedFeed();
        private final Muzzle muzzle = new Muzzle();
        private final MachineBeamDriver driver = new MachineBeamDriver(this.muzzle);
        private @Nullable LensFeed next;
        private @Nullable Level level;
        private @Nullable BlockPos muzzlePos;
        private WideBeam.@Nullable Trace trace;
        private long tickedAt = Long.MIN_VALUE;

        private Cannon(Key key) {
            this.key = key;
        }

        private BlockPos base() {
            return this.key.base;
        }

        private void feed(LensFeed feeder, ServerLevel level, BlockPos muzzle, Set<BlockPos> upstream) {
            if (this.level != level) {
                clear();
                this.level = level;
            }
            long now = level.getGameTime();
            this.merged.see(feeder, feeder.source, now);
            if (this.tickedAt == now) return;
            this.tickedAt = now;
            this.merged.prune(now);

            if (!Objects.equals(muzzle, this.muzzlePos)) this.driver.clearTarget(true);
            this.muzzlePos = muzzle;

            MountedCompressionCannonBaseBlockEntity cannonBase =
                    level.getBlockEntity(base()) instanceof MountedCompressionCannonBaseBlockEntity found ? found : null;
            if (cannonBase == null || !cannonBase.feed(this.driver.isGrowing())) {
                this.trace = null;
                this.driver.clearTarget(true);
                if (this.next != null) this.next.clear();
                return;
            }

            Couple<Vec3> beam = this.muzzle.beam();
            Vec3 direction = Vec3.atLowerCornerOf(this.muzzle.facing().getNormal());
            this.trace = WideBeam.arc(level, muzzle, beam.getFirst(), direction, this.muzzle.beamLength(),
                    CannonArc.localGravity());

            BlockHitResult downstream = LensPick.pick(level, this.trace.feed());
            if (downstream != null) {
                this.driver.clearTarget(true);
                if (this.next == null) this.next = new LensFeed(this.muzzle);
                this.next.tick(level, downstream, upstream);
            } else {
                if (this.next != null) this.next.clear();
                this.driver.tick(level);
            }

            cannonBase.fed(this.driver.isResizing(), this.driver.isGrowing());
        }

        private boolean working() {
            return this.driver.hasTarget() || (this.next != null && this.next.working());
        }

        private void clear() {
            this.driver.clearTarget(true);
            if (this.next != null) this.next.clear();
            this.muzzlePos = null;
            this.trace = null;
            this.tickedAt = Long.MIN_VALUE;
        }

        private final class Muzzle implements MachineBeamDriver.Host {
            private Direction facing() {
                BlockState state = level == null ? null : level.getBlockState(base());
                return state != null && state.getBlock() instanceof MountedCompressionCannonBaseBlock
                        ? state.getValue(MountedCompressionCannonBaseBlock.FACING)
                        : Direction.NORTH;
            }

            @Override
            public @Nullable Level hostLevel() {
                return merged.hostLevel();
            }

            @Override
            public BlockPos hostPos() {
                return muzzlePos != null ? muzzlePos : base();
            }

            @Override
            public @Nullable LaserBehaviour laser() {
                return null;
            }

            @Override
            public Couple<Vec3> beam() {
                Vec3 normal = Vec3.atLowerCornerOf(facing().getNormal());
                Vec3 start = Vec3.atCenterOf(hostPos()).add(normal.scale(MUZZLE));
                return Couple.create(start, start.add(normal.scale(beamLength())));
            }

            @Override
            public float beamLength() {
                return (float) DeviceRanges.mountedCannonRange() + 1.0F;
            }

            @Override
            public double goalScale() {
                return merged.goalScale();
            }

            @Override
            public double wantedScale() {
                return merged.wantedScale();
            }

            @Override
            public boolean beamGrowing() {
                return merged.beamGrowing();
            }

            @Override
            public ScaleBounds bounds() {
                return fuelled(DeviceRanges.of(DeviceRanges.Device.BLOCK_SHRINKRAYS));
            }

            @Override
            public ScaleBounds fuelled(ScaleBounds range) {
                return merged.fuelled(range);
            }

            @Override
            public double transitionTicks() {
                return merged.transitionTicks();
            }

            @Override
            public BeamSession.Pace pace() {
                return merged.pace();
            }

            @Override
            public int acquireSlowdown() {
                return merged.acquireSlowdown();
            }

            @Override
            public boolean hostRemoved() {
                return merged.hostRemoved();
            }

            @Override
            public @Nullable UUID beamSource() {
                return level == null ? null : MountedCompressionCannonBaseBlock.sourceId(level, base());
            }

            @Override
            public boolean targetsContraptions() {
                return merged.targetsContraptions();
            }

            @Override
            public boolean targetsEntities() {
                return merged.targetsEntities();
            }

            @Override
            public WideBeam.@Nullable Trace wideBeam() {
                return trace;
            }
        }
    }
}
