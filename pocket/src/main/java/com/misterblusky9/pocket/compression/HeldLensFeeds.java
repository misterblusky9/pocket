package com.misterblusky9.pocket.compression;

import com.misterblusky9.pocket.item.ShrinkrayFuel;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import dev.simulated_team.simulated.content.blocks.lasers.LaserBehaviour;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class HeldLensFeeds {
    private static final Map<UUID, Held> FEEDS = new ConcurrentHashMap<>();

    private HeldLensFeeds() {}

    public static @Nullable BlockHitResult aimed(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(range));
        BlockHitResult hit = player.level().clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return LensPick.pick(player.level(), hit);
    }

    public static boolean feed(
            ServerPlayer player, InteractionHand hand, BlockHitResult lens, double goal, double wanted,
            ScaleBounds limits, ShrinkrayFuel burning
    ) {
        Held held = FEEDS.computeIfAbsent(player.getUUID(), id -> new Held());
        held.player = player;
        held.goal = goal;
        held.wanted = wanted;
        held.limits = limits;
        held.burning = burning;
        held.feed.tick(player.serverLevel(), lens);
        if (!held.feed.working()) return true;
        if (held.fuel == null || held.hand != hand) {
            held.hand = hand;
            held.fuel = new BeamSession(player.getUUID(), hand, 0,
                    player.isCreative() ? 0.0F : CompressionSessions.LEVITITE_PER_TICK, player.level().getGameTime());
        }
        if (held.fuel.drain(player)) return true;
        held.feed.clear();
        return false;
    }

    public static void release(ServerPlayer player) {
        Held held = FEEDS.remove(player.getUUID());
        if (held != null) held.feed.clear();
    }

    private static final class Held implements MachineBeamDriver.Host {
        private final LensFeed feed = new LensFeed(this);
        private @Nullable ServerPlayer player;
        private @Nullable BeamSession fuel;
        private @Nullable InteractionHand hand;
        private double goal = ScaleBounds.FULL;
        private double wanted = ScaleBounds.FULL;
        private ScaleBounds limits = ScaleBounds.SAFE;
        private ShrinkrayFuel burning = ShrinkrayFuel.LEVITITE_BLEND;

        @Override
        public @Nullable Level hostLevel() {
            return this.player == null ? null : this.player.level();
        }

        @Override
        public BlockPos hostPos() {
            return this.player == null ? BlockPos.ZERO : this.player.blockPosition();
        }

        @Override
        public @Nullable LaserBehaviour laser() {
            return null;
        }

        @Override
        public Couple<Vec3> beam() {
            Vec3 eye = this.player == null ? Vec3.ZERO : this.player.getEyePosition();
            return Couple.create(eye, eye);
        }

        @Override
        public float beamLength() {
            return 0.0F;
        }

        @Override
        public double goalScale() {
            return this.goal;
        }

        @Override
        public double wantedScale() {
            return this.wanted;
        }

        @Override
        public ScaleBounds bounds() {
            return this.limits;
        }

        @Override
        public ScaleBounds fuelled(ScaleBounds range) {
            return this.burning.within(range);
        }

        @Override
        public double transitionTicks() {
            return Pym.resize().defaultTransitionTicks();
        }

        @Override
        public BeamSession.Pace pace() {
            return BeamSession.Pace.HELD_BEAM;
        }

        @Override
        public int acquireSlowdown() {
            return 1;
        }

        @Override
        public boolean hostRemoved() {
            return this.player == null || this.player.isRemoved();
        }

        @Override
        public @Nullable UUID beamSource() {
            return this.player == null ? null : this.player.getUUID();
        }
    }
}
