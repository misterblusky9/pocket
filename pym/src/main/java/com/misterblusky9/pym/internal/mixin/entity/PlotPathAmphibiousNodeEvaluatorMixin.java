package com.misterblusky9.pym.internal.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.misterblusky9.pym.internal.entity.PlotPathScale;
import net.minecraft.world.level.pathfinder.AmphibiousNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AmphibiousNodeEvaluator.class)
public abstract class PlotPathAmphibiousNodeEvaluatorMixin {
    @ModifyExpressionValue(
            method = "getNeighbors",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;maxUpStep()F")
    )
    private float pym$plotStep(float step) {
        return (float) (step / ((PlotPathScale) (Object) this).pym$plotScale());
    }
}
