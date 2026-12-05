package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.drive.TrainPropulsion;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TrainPropulsion.class, remap = false)
public abstract class TrainPropulsionScaleMixin {
    @ModifyReturnValue(method = "bodySpeedCapMps", at = @At("RETURN"), remap = false)
    private static double pym$bodySpeedCap(double cap, SableTrain train) {
        return cap * TrainScale.of(train == null ? null : TrainScale.carBody(train.car()));
    }
}
