package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.drive.SableTrainDriver;
import com.misterblusky9.pym.internal.compat.loconautics.LoconauticsCompat;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SableTrainDriver.class, remap = false)
public abstract class TrainDriverResizeMixin {
    @Inject(method = {"lambda$onPhysicsTick$0", "lambda$onPostPhysicsTick$1"}, at = @At("HEAD"), cancellable = true, remap = false)
    private static void pym$suspendDrive(double dt, PhysicsPipeline pipeline, ServerSubLevelContainer container,
                                         ServerSubLevel body, SableTrain train, SableTrain.Car car, CallbackInfo ci) {
        if (!LoconauticsCompat.suspendDrive(body, train)) return;
        LoconauticsCompat.releaseRailGuides(body);
        ci.cancel();
    }
}
