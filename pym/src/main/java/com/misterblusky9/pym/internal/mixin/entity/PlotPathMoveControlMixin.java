package com.misterblusky9.pym.internal.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.misterblusky9.pym.internal.entity.PlotPathing;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MoveControl.class)
public abstract class PlotPathMoveControlMixin {
    @Shadow @Final protected Mob mob;

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F"))
    private float pym$plotJumpReach(float reach) {
        double scale = PlotPathing.scale(this.mob);
        if (PlotPathing.isUnit(scale)) return reach;
        float plotWidth = (float) (this.mob.getBbWidth() / scale);
        return (float) (Math.max(1.0F, plotWidth) * scale * scale);
    }
}
