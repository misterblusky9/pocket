package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.glue.RollDynamics;
import com.misterblusky9.pym.internal.compat.loconautics.TrainForces;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RollDynamics.class, remap = false)
public abstract class RollDynamicsHostPushMixin {
    @WrapOperation(
            method = {"torsion", "curveRelief"},
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/drive/TrackHostMotion;pushHost(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Lorg/joml/Vector3dc;Lorg/joml/Vector3dc;)V"),
            remap = false)
    private static void pym$pushHostWithDeliveredImpulse(ServerSubLevel host, Vector3dc point, Vector3dc impulse,
                                                            Operation<Void> original,
                                                            @Local(argsOnly = true) RollDynamics.Step step) {
        original.call(host, point, TrainForces.hostReaction(step == null ? null : step.sub(), impulse));
    }
}
