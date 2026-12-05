package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lycoris.loconautics.common.impact.TrainKnockback;
import com.lycoris.loconautics.content.knuckle.KnuckleRailCoupler;
import com.lycoris.loconautics.trainphysics.coupling.CouplerTwist;
import com.lycoris.loconautics.trainphysics.drive.SableTrainDriver;
import com.lycoris.loconautics.trainphysics.drive.TrainBrakes;
import com.lycoris.loconautics.trainphysics.glue.WheelSupports;
import com.misterblusky9.pym.internal.compat.loconautics.TrainForces;
import dev.ryanhcode.sable.api.physics.force.ForceTotal;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = {
        SableTrainDriver.class,
        TrainBrakes.class,
        CouplerTwist.class,
        KnuckleRailCoupler.class,
        WheelSupports.class,
        TrainKnockback.class
}, remap = false)
public abstract class TrainForceContextMixin {
    @WrapOperation(
            method = {"applyDerailedGroundDrive", "applyTangentialDrive", "readBackSpeed", "applyResistance",
                    "relieveSlopeGravity", "solve", "apply", "drive", "applyPendingKnockback"},
            at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/api/physics/handle/RigidBodyHandle;applyForcesAndReset(Ldev/ryanhcode/sable/api/physics/force/ForceTotal;)V"),
            remap = false)
    private static void pym$flushAsOwnForce(RigidBodyHandle handle, ForceTotal forces, Operation<Void> original) {
        TrainForces.flush(handle, () -> original.call(handle, forces));
    }
}
