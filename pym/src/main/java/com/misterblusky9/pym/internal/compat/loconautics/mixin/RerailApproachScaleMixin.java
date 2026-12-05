package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.spawn.RerailApproach;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = RerailApproach.class, remap = false)
public abstract class RerailApproachScaleMixin {
    @WrapMethod(method = "tryAutoRerail", remap = false)
    private static boolean pym$rerailAtCarScale(SableTrain train, Operation<Boolean> original) {
        TrainScale.enterTrain(train);
        try {
            return original.call(train);
        } finally {
            TrainScale.exitCar();
        }
    }
}
