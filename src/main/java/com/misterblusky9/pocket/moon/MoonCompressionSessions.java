package com.misterblusky9.pocket.moon;

import com.misterblusky9.pocket.compression.BeamSession;
import com.misterblusky9.pocket.scale.ScaleLadder;
import com.misterblusky9.pym.api.ScaleBounds;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.UUID;

@EventBusSubscriber(modid = "pocket")
public final class MoonCompressionSessions {
    public static final int SWEEPS_TO_ACQUIRE = 3;
    private static final int ACQUIRE_TICKS = 70 * SWEEPS_TO_ACQUIRE;
    private static final int INSTANT_ACQUIRE_TICKS = 3;
    private static final int ACQUIRE_LEVITITE = 2000;
    private static final int REBOUND_SETTLE_TICKS = 9;
    private static final int REBOUND_HALF_TICKS = 120;
    private static final int REBOUND_QUARTER_TICKS = 100;
    private static final int REBOUND_EIGHTH_TICKS = 80;
    private static final int REBOUND_SIXTEENTH_TICKS = 200;
    private static final int REBOUND_GROWN_TICKS = 200;
    private static final double SMALLEST = ScaleBounds.SAFE.min();
    private static final float NEFARIO_REGROWTH_MID_SCALE =
            (float) ((SMALLEST + ScaleBounds.FULL) * 0.5D);

    private static Session session;
    private static MinecraftServer reboundServer;
    private static long reboundAt = Long.MIN_VALUE;
    private static boolean reboundActive;
    private static float reboundSurfaceX;
    private static float reboundSurfaceZ;
    private static UUID reboundOwner;
    private static boolean reboundAdvancementAwarded;

    public static boolean hold(
            ServerPlayer player,
            double goal,
            InteractionHand hand,
            MoonTargeting.Hit hit,
            boolean growingIntent
    ) {
        if (player == null || hit == null) return false;
        MoonLightLag.hold(player, goal, hand, hit, growingIntent);
        return true;
    }

    static boolean deliverHold(
            ServerPlayer player,
            double goal,
            InteractionHand hand,
            MoonTargeting.Hit hit,
            boolean growingIntent
    ) {
        if (player == null || hit == null) return false;
        if (reboundActive && reboundServer == player.serverLevel().getServer()) return true;
        long now = player.level().getGameTime();
        MinecraftServer server = player.serverLevel().getServer();
        refreshNefarioTimer(server, goal, now);
        refreshGrownTimer(server, now);

        if (session != null) {
            if (!session.beam.heldBy(player)) return false;
            if (session.goal != goal || session.autoRelease) {
                end(session, true);
            } else {
                session.beam.hold(now);
                return true;
            }
        }

        boolean growing = growingIntent;
        if (growing && MoonScale.targetRung(server) < ScaleBounds.FULL) cancelRebound();
        float levitite = player.isCreative() ? 0.0F : (float) ACQUIRE_LEVITITE / ACQUIRE_TICKS;
        session = new Session(
                server,
                new BeamSession(player.getUUID(), hand, ACQUIRE_TICKS, levitite, now),
                goal,
                growing,
                hit.surfaceX(),
                hit.surfaceZ()
        );
        MoonScaleNetwork.broadcastEffectBegin(
                growing,
                false,
                ACQUIRE_TICKS,
                hit.surfaceX(),
                hit.surfaceZ()
        );
        return true;
    }

    public static boolean renew(ServerPlayer player, double goal) {
        return MoonLightLag.renew(player, goal);
    }

    public static void instant(
            ServerPlayer player,
            double goal,
            MoonTargeting.Hit hit
    ) {
        if (player == null || hit == null) return;
        MoonLightLag.instant(player, goal, hit);
    }

    static void deliverInstant(
            ServerPlayer player,
            double goal,
            MoonTargeting.Hit hit
    ) {
        if (player == null || hit == null) return;
        if (reboundActive && reboundServer == player.serverLevel().getServer()) return;
        if (session != null) end(session, true);

        MinecraftServer server = player.serverLevel().getServer();
        refreshNefarioTimer(server, goal, player.level().getGameTime());
        double current = MoonScale.rung(server);
        boolean growing = goal > current;
        if (growing || current > ScaleBounds.FULL) cancelRebound();

        session = new Session(
                server,
                new BeamSession(player.getUUID(), player.getUsedItemHand(), INSTANT_ACQUIRE_TICKS, 0.0F,
                        player.level().getGameTime()),
                goal,
                growing,
                hit.surfaceX(),
                hit.surfaceZ()
        );
        session.autoRelease = true;
        session.directDrive = true;

        MoonScaleNetwork.broadcastEffectBegin(
                growing,
                true,
                INSTANT_ACQUIRE_TICKS,
                hit.surfaceX(),
                hit.surfaceZ()
        );
        MoonScale.transitionTo(server, goal);
        if (goal < ScaleBounds.FULL) {
            scheduleRebound(
                    session,
                    goal,
                    player.level().getGameTime(),
                    REBOUND_SETTLE_TICKS,
                    goal == SMALLEST
            );
        }
    }

    public static void release(ServerPlayer player) {
        MoonLightLag.release(player);
    }

    public static void reset() {
        MoonLightLag.clear(null);
        deliverRelease(null);
    }

    public static void abandon(ServerPlayer player) {
        MoonLightLag.clear(player);
        deliverRelease(player);
    }

    static void deliverRelease(ServerPlayer player) {
        if (session == null) return;
        if (player != null && !session.beam.heldBy(player)) return;
        end(session, true);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (reboundServer != null && reboundServer != event.getServer()) clearRebound();
        MoonLightLag.tick(event.getServer());
        MoonScale.tick(event.getServer());
        scheduleGrownRebound(event.getServer());
        tickRebound(event.getServer());

        Session current = session;
        if (current == null) return;
        if (current.server != event.getServer()) {
            end(current, true);
            return;
        }

        ServerPlayer holder = event.getServer().getPlayerList().getPlayer(current.beam.holder());
        if (holder == null) {
            end(current, true);
            return;
        }

        long now = holder.level().getGameTime();
        if (!current.autoRelease && current.beam.expired(now)) {
            end(current, true);
            return;
        }

        if (!tick(current, holder)) end(current, true);
    }

    private static boolean tick(Session session, ServerPlayer holder) {
        BeamSession beam = session.beam;
        if (!beam.sealed()) {
            if (!beam.acquire(holder)) {
                holder.displayClientMessage(Component.translatable("pocket.message.no_power"), true);
                return false;
            }
            return true;
        }

        MinecraftServer server = holder.serverLevel().getServer();
        double current = MoonScale.rung(server);
        boolean arrived = session.growing ? current >= session.goal : current <= session.goal;
        if (arrived && !MoonScale.isTransitioning(server)) {
            if (current < ScaleBounds.FULL) {
                scheduleRebound(
                        session,
                        current,
                        holder.level().getGameTime(),
                        0,
                        current == SMALLEST && !session.directDrive && !session.autoRelease
                );
            }
            return !session.autoRelease;
        }

        if (session.directDrive) return true;

        double next = ScaleLadder.stepToward(current, session.goal);
        BeamSession.Tick tick = beam.advance(BeamSession.Pace.HELD_BEAM, next == session.goal);
        if (tick.pulse()) MoonScaleNetwork.broadcastEffectPulse();
        if (!tick.step() || MoonScale.isTransitioning(server)) return true;

        if (current > ScaleBounds.FULL && next <= ScaleBounds.FULL) cancelRebound();
        if (next == session.goal && next < ScaleBounds.FULL) {
            scheduleRebound(
                    session,
                    next,
                    holder.level().getGameTime(),
                    REBOUND_SETTLE_TICKS,
                    next == SMALLEST && !session.directDrive && !session.autoRelease
            );
        }
        MoonScale.transitionTo(server, next);
        beam.stepped();
        return true;
    }


    private static void scheduleRebound(
            Session source,
            double scale,
            long now,
            int settleTicks,
            boolean awardNefarioPrinciple
    ) {
        if (reboundActive || reboundAt != Long.MIN_VALUE) return;
        reboundServer = source.server;
        reboundAt = now + Math.max(0, settleTicks) + reboundDelay(scale);
        reboundSurfaceX = source.surfaceX;
        reboundSurfaceZ = source.surfaceZ;
        reboundOwner = awardNefarioPrinciple && scale == SMALLEST ? source.beam.holder() : null;
        reboundAdvancementAwarded = false;
    }

    private static void refreshNefarioTimer(
            MinecraftServer server,
            double requested,
            long now
    ) {
        if (requested != SMALLEST) return;
        if (reboundActive || reboundAt == Long.MIN_VALUE || reboundServer != server) return;
        if (MoonScale.isTransitioning(server) || MoonScale.rung(server) != SMALLEST) return;
        reboundAt = now + REBOUND_SIXTEENTH_TICKS;
        reboundAdvancementAwarded = false;
    }

    private static void refreshGrownTimer(MinecraftServer server, long now) {
        if (reboundActive || reboundAt == Long.MIN_VALUE || reboundServer != server) return;
        if (MoonScale.targetRung(server) <= ScaleBounds.FULL) return;
        reboundAt = now + REBOUND_GROWN_TICKS;
    }

    private static void scheduleGrownRebound(MinecraftServer server) {
        if (reboundActive || reboundAt != Long.MIN_VALUE) return;
        if (MoonScale.targetRung(server) <= ScaleBounds.FULL) return;
        reboundServer = server;
        reboundAt = server.overworld().getGameTime() + REBOUND_SETTLE_TICKS + REBOUND_GROWN_TICKS;
        reboundSurfaceX = session == null ? 0.0F : session.surfaceX;
        reboundSurfaceZ = session == null ? 0.0F : session.surfaceZ;
        reboundOwner = null;
        reboundAdvancementAwarded = false;
    }

    private static int reboundDelay(double scale) {
        if (scale >= 0.5D) return REBOUND_HALF_TICKS;
        if (scale >= 0.25D) return REBOUND_QUARTER_TICKS;
        if (scale > SMALLEST) return REBOUND_EIGHTH_TICKS;
        return REBOUND_SIXTEENTH_TICKS;
    }

    private static void tickRebound(MinecraftServer server) {
        if (reboundServer != server) return;

        if (reboundActive) {
            if (reboundOwner != null
                    && !reboundAdvancementAwarded
                    && MoonScale.isTransitioning(server)
                    && MoonScale.get(server) >= NEFARIO_REGROWTH_MID_SCALE) {
                reboundAdvancementAwarded = awardNefarioPrinciple(server, reboundOwner);
            }

            if (!MoonScale.isTransitioning(server) && MoonScale.rung(server) == ScaleBounds.FULL) {
                MoonScaleNetwork.broadcastEffectRelease();
                clearRebound();
            }
            return;
        }

        if (reboundAt == Long.MIN_VALUE) return;

        long now = server.overworld().getGameTime();
        if (now < reboundAt) return;
        if (MoonScale.rung(server) == ScaleBounds.FULL) {
            clearRebound();
            return;
        }

        if (session != null && session.server == server) end(session, true);
        reboundAt = Long.MIN_VALUE;
        reboundActive = true;
        MoonScaleNetwork.broadcastEffectBegin(
                MoonScale.rung(server) < ScaleBounds.FULL,
                true,
                INSTANT_ACQUIRE_TICKS,
                reboundSurfaceX,
                reboundSurfaceZ
        );
        MoonScale.transitionTo(server, ScaleBounds.FULL);
    }

    private static boolean awardNefarioPrinciple(MinecraftServer server, UUID playerId) {
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) return false;

        AdvancementHolder advancement = server.getAdvancements().get(
                ResourceLocation.fromNamespaceAndPath("pocket", "nefario_principle")
        );
        if (advancement == null) return false;

        player.getAdvancements().award(advancement, "principle");
        return true;
    }

    private static void cancelRebound() {
        if (reboundActive) return;
        clearRebound();
    }

    private static void clearRebound() {
        reboundServer = null;
        reboundAt = Long.MIN_VALUE;
        reboundActive = false;
        reboundSurfaceX = 0.0F;
        reboundSurfaceZ = 0.0F;
        reboundOwner = null;
        reboundAdvancementAwarded = false;
    }

    private static void end(Session value, boolean notify) {
        if (session == value) session = null;
        if (notify) MoonScaleNetwork.broadcastEffectRelease();
    }

    private static final class Session {
        private final MinecraftServer server;
        private final BeamSession beam;
        private final double goal;
        private final boolean growing;
        private final float surfaceX;
        private final float surfaceZ;
        private boolean autoRelease;
        private boolean directDrive;

        private Session(
                MinecraftServer server,
                BeamSession beam,
                double goal,
                boolean growing,
                float surfaceX,
                float surfaceZ
        ) {
            this.server = server;
            this.beam = beam;
            this.goal = goal;
            this.growing = growing;
            this.surfaceX = surfaceX;
            this.surfaceZ = surfaceZ;
        }
    }

    private MoonCompressionSessions() {}
}
