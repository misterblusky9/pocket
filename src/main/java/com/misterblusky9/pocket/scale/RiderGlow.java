package com.misterblusky9.pocket.scale;

import com.misterblusky9.pocket.network.EntityCompressionGlowPayload;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.api.event.ResizeFollowedEvent;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class RiderGlow {
    private static final int REFRESH_TICKS = 5;
    private static final int GLOW_TICKS = 15;

    private static final Map<UUID, Ride> RIDES = new HashMap<>();

    private static final class Ride {
        private final Entity entity;
        private final ServerSubLevel subLevel;
        private boolean growing;

        private Ride(Entity entity, ServerSubLevel subLevel, boolean growing) {
            this.entity = entity;
            this.subLevel = subLevel;
            this.growing = growing;
        }
    }

    private RiderGlow() {}

    static void onFollowed(ResizeFollowedEvent event) {
        Entity entity = event.entity();
        if (entity == null || !(entity.level() instanceof ServerLevel)) return;
        ServerSubLevel subLevel = rideOf(entity);
        if (subLevel == null) return;
        Boolean direction = direction(subLevel);
        boolean growing = direction != null ? direction : event.scale() > Pym.entities().scaleOf(entity);
        Ride ride = RIDES.get(entity.getUUID());
        if (ride != null && ride.entity == entity && ride.subLevel == subLevel && ride.growing == growing) return;
        RIDES.put(entity.getUUID(), new Ride(entity, subLevel, growing));
        EntityCompressionGlowPayload.send(entity, growing, GLOW_TICKS);
    }

    static void onServerTick(ServerTickEvent.Post event) {
        if (RIDES.isEmpty()) return;
        Iterator<Ride> rides = RIDES.values().iterator();
        while (rides.hasNext()) {
            Ride ride = rides.next();
            if (!riding(ride)) {
                rides.remove();
                continue;
            }
            long now = ride.subLevel.getLevel().getGameTime();
            Boolean direction = direction(ride.subLevel);
            boolean turned = direction != null && direction != ride.growing;
            if (direction != null) ride.growing = direction;
            if (turned || now % REFRESH_TICKS == 0) {
                EntityCompressionGlowPayload.send(ride.entity, ride.growing, GLOW_TICKS);
            }
        }
    }

    static void onServerStopped(ServerStoppedEvent event) {
        RIDES.clear();
    }

    private static boolean riding(Ride ride) {
        Entity entity = ride.entity;
        ServerSubLevel subLevel = ride.subLevel;
        if (entity.isRemoved() || !entity.isAlive() || subLevel.isRemoved()) return false;
        if (rideOf(entity) != subLevel) return false;
        long now = subLevel.getLevel().getGameTime();
        return !Pym.scale().isSettled(subLevel) || Pym.resize().driven(subLevel, now);
    }

    private static @Nullable Boolean direction(ServerSubLevel subLevel) {
        double current = Pym.scale().of(subLevel);
        double target = Pym.scale().target(subLevel);
        if (!ScaleBounds.isValid(current) || !ScaleBounds.isValid(target) || ScaleBounds.same(current, target)) {
            return null;
        }
        return target > current;
    }

    private static @Nullable ServerSubLevel rideOf(Entity entity) {
        ServerSubLevel seat = CreateSeatResizeFollower.seatSubLevel(entity);
        if (seat != null) return seat;
        SubLevel tracking = Sable.HELPER.getTrackingSubLevel(entity);
        if (tracking == null) tracking = Sable.HELPER.getContaining(entity);
        return tracking instanceof ServerSubLevel server && !server.isRemoved() ? server : null;
    }
}
