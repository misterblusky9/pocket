package com.misterblusky9.pocket.moon;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class MoonLightLag {
    public static final int ROUND_TRIP_TICKS = 51;

    private static final Deque<Beam> IN_FLIGHT = new ArrayDeque<>();
    private static final Map<UUID, Emission> LAST = new HashMap<>();

    static void hold(
            ServerPlayer player,
            double goal,
            InteractionHand hand,
            MoonTargeting.Hit hit,
            boolean growing
    ) {
        if (player == null || hit == null) return;
        emit(player, new Emission(goal, hand, hit, growing, player.level().getGameTime()));
    }

    static boolean renew(ServerPlayer player, double goal) {
        if (player == null) return false;
        Emission last = LAST.get(player.getUUID());
        if (last == null || last.goal() != goal) return false;

        long now = player.level().getGameTime();
        if (now - last.tick() > 1L) return false;

        emit(player, new Emission(last.goal(), last.hand(), last.hit(), last.growing(), now));
        return true;
    }

    static void instant(
            ServerPlayer player,
            double goal,
            MoonTargeting.Hit hit
    ) {
        if (player == null || hit == null) return;
        IN_FLIGHT.addLast(new Beam(
                Kind.INSTANT,
                player.getUUID(),
                goal,
                player.getUsedItemHand(),
                hit,
                false,
                player.level().getGameTime() + ROUND_TRIP_TICKS
        ));
    }

    static void release(ServerPlayer player) {
        if (player == null) return;
        UUID holder = player.getUUID();
        boolean painting = LAST.remove(holder) != null;
        if (!painting && !inFlight(holder)) return;

        IN_FLIGHT.addLast(new Beam(
                Kind.RELEASE,
                holder,
                Double.NaN,
                null,
                null,
                false,
                player.level().getGameTime() + ROUND_TRIP_TICKS
        ));
    }

    static void tick(MinecraftServer server) {
        if (IN_FLIGHT.isEmpty()) return;
        long now = server.overworld().getGameTime();

        while (!IN_FLIGHT.isEmpty() && IN_FLIGHT.peekFirst().arriveTick() <= now) {
            land(server, IN_FLIGHT.removeFirst());
        }
    }

    static void clear(ServerPlayer player) {
        if (player == null) {
            IN_FLIGHT.clear();
            LAST.clear();
            return;
        }

        UUID holder = player.getUUID();
        LAST.remove(holder);
        Iterator<Beam> beams = IN_FLIGHT.iterator();
        while (beams.hasNext()) {
            if (beams.next().holder().equals(holder)) beams.remove();
        }
    }

    private static void emit(ServerPlayer player, Emission emission) {
        LAST.put(player.getUUID(), emission);
        IN_FLIGHT.addLast(new Beam(
                Kind.HOLD,
                player.getUUID(),
                emission.goal(),
                emission.hand(),
                emission.hit(),
                emission.growing(),
                emission.tick() + ROUND_TRIP_TICKS
        ));
    }

    private static boolean inFlight(UUID holder) {
        for (Beam beam : IN_FLIGHT) {
            if (beam.holder().equals(holder)) return true;
        }
        return false;
    }

    private static void land(MinecraftServer server, Beam beam) {
        ServerPlayer holder = server.getPlayerList().getPlayer(beam.holder());
        if (holder == null) return;

        switch (beam.kind()) {
            case HOLD -> MoonCompressionSessions.deliverHold(
                    holder, beam.goal(), beam.hand(), beam.hit(), beam.growing());
            case INSTANT -> MoonCompressionSessions.deliverInstant(holder, beam.goal(), beam.hit());
            case RELEASE -> MoonCompressionSessions.deliverRelease(holder);
        }
    }

    private enum Kind { HOLD, INSTANT, RELEASE }

    private record Beam(
            Kind kind,
            UUID holder,
            double goal,
            InteractionHand hand,
            MoonTargeting.Hit hit,
            boolean growing,
            long arriveTick
    ) {}

    private record Emission(
            double goal,
            InteractionHand hand,
            MoonTargeting.Hit hit,
            boolean growing,
            long tick
    ) {}

    private MoonLightLag() {}
}
