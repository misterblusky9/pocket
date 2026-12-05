package com.misterblusky9.pym.internal.mixin.entity;

import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.internal.entity.EntityScaleTracker;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDimensionsScaleMixin {
    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
    private void pym$scaleLivingDimensions(
            Pose pose,
            CallbackInfoReturnable<EntityDimensions> cir
    ) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (pose == Pose.SLEEPING) {
            double sleeper = EntityScaleTracker.fixedDimensionScale(self);
            if (Math.abs(sleeper - 1.0D) <= ScaleBounds.EPSILON) return;
            EntityDimensions bed = cir.getReturnValue();
            float factor = (float) sleeper;
            cir.setReturnValue(EntityDimensions.fixed(bed.width() * factor, bed.height() * factor)
                    .withEyeHeight(bed.eyeHeight() * factor));
            return;
        }
        double scale = EntityScaleTracker.dimensionScale(self);
        if (Math.abs(scale - 1.0D) <= ScaleBounds.EPSILON) return;
        cir.setReturnValue(EntityScaleTracker.applyScale(cir.getReturnValue(), scale));
    }
}
