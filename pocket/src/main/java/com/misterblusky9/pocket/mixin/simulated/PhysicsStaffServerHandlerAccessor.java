package com.misterblusky9.pocket.mixin.simulated;

import dev.simulated_team.simulated.content.physics_staff.PhysicsStaffServerHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;
import java.util.UUID;

@Mixin(value = PhysicsStaffServerHandler.class, remap = false)
public interface PhysicsStaffServerHandlerAccessor {
    @Accessor("locks")
    Map<UUID, ?> pocket$locks();
}
