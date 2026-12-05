package com.misterblusky9.pym.internal.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Camera.class)
public abstract class SleepingCameraScaleMixin {
    @ModifyExpressionValue(method = "setup", at = @At(value = "CONSTANT", args = "floatValue=0.3F"))
    private float pym$sleepLiftAtSleeperScale(
            float lift, @Local(argsOnly = true) Entity entity, @Local(argsOnly = true) float partialTick
    ) {
        double scale = Pym.entities().renderScale(entity, partialTick);
        return ScaleBounds.isValid(scale) ? (float) (lift * scale) : lift;
    }
}
