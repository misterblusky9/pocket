package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misterblusky9.pym.internal.compat.loconautics.TrainForces;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.lycoris.loconautics.content.buffer.BufferSpring", remap = false)
public abstract class BufferSpringForceMixin {
    @WrapOperation(
            method = "deliver",
            at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/api/physics/handle/RigidBodyHandle;applyImpulseAtPoint(Lorg/joml/Vector3dc;Lorg/joml/Vector3dc;)V"),
            remap = false)
    private static void pym$pushAsOwnForce(RigidBodyHandle handle, Vector3dc plotPoint, Vector3dc localImpulse,
                                              Operation<Void> original) {
        TrainForces.pointImpulse(handle, plotPoint, localImpulse, () -> original.call(handle, plotPoint, localImpulse));
    }
}
