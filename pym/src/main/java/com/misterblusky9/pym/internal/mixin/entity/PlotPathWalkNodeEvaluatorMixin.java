package com.misterblusky9.pym.internal.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.misterblusky9.pym.internal.entity.PlotPathScale;
import com.misterblusky9.pym.internal.entity.PlotPathing;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(WalkNodeEvaluator.class)
public abstract class PlotPathWalkNodeEvaluatorMixin {
    @ModifyExpressionValue(
            method = {"isDiagonalValid", "tryJumpOn"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;getBbWidth()F")
    )
    private float pym$plotWidth(float width) {
        return (float) (width / this.pym$scale());
    }

    @ModifyExpressionValue(
            method = "tryJumpOn",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;getBbHeight()F")
    )
    private float pym$plotHeight(float height) {
        return (float) (height / this.pym$scale());
    }

    @ModifyExpressionValue(
            method = {"getNeighbors", "getMobJumpHeight"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;maxUpStep()F")
    )
    private float pym$plotStep(float step) {
        return (float) (step / this.pym$scale());
    }

    @ModifyVariable(method = "canReachWithoutCollision", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
    private AABB pym$plotBox(AABB box) {
        double scale = this.pym$scale();
        if (PlotPathing.isUnit(scale)) return box;
        double centreX = (box.minX + box.maxX) * 0.5;
        double centreZ = (box.minZ + box.maxZ) * 0.5;
        double halfX = box.getXsize() * 0.5 / scale;
        double halfZ = box.getZsize() * 0.5 / scale;
        return new AABB(
                centreX - halfX, box.minY, centreZ - halfZ,
                centreX + halfX, box.minY + box.getYsize() / scale, centreZ + halfZ
        );
    }

    @Unique
    private double pym$scale() {
        return ((PlotPathScale) (Object) this).pym$plotScale();
    }
}
