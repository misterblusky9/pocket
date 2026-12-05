package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = RigidBodyHandle.class, remap = false)
public interface HandleBodyAccess {
    @Accessor(value = "body", remap = false)
    PhysicsPipelineBody pym$body();
}
