package com.misterblusky9.pocket.compat.simulated;

import com.misterblusky9.pocket.mixin.simulated.PhysicsStaffServerHandlerAccessor;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.simulated_team.simulated.content.physics_staff.PhysicsStaffServerHandler;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public final class WandLocks {
    public static List<UUID> unlock(ServerLevel level, Collection<ServerSubLevel> parts) {
        PhysicsStaffServerHandler handler = PhysicsStaffServerHandler.get(level);
        List<UUID> unlocked = new ArrayList<>();
        for (ServerSubLevel part : parts) {
            UUID id = part.getUniqueId();
            if (!((PhysicsStaffServerHandlerAccessor) handler).pocket$locks().containsKey(id)) continue;
            handler.toggleLock(id);
            unlocked.add(id);
        }
        return unlocked;
    }

    public static void relock(ServerLevel level, List<UUID> unlocked) {
        for (UUID id : unlocked) PhysicsStaffServerHandler.get(level).toggleLock(id);
    }

    private WandLocks() {}
}
