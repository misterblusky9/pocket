package com.misterblusky9.pym.internal.mixin.entity;

import com.misterblusky9.pym.internal.entity.PlotPathScale;
import com.misterblusky9.pym.internal.entity.PlotPathing;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NodeEvaluator.class)
public abstract class PlotPathNodeEvaluatorMixin implements PlotPathScale {
    @Shadow protected int entityWidth;
    @Shadow protected int entityHeight;
    @Shadow protected int entityDepth;

    @Unique private double pym$plotScale = 1.0;

    @Inject(method = "prepare", at = @At("TAIL"))
    private void pym$plotDimensions(PathNavigationRegion level, Mob mob, CallbackInfo ci) {
        this.pym$plotScale = PlotPathing.scale(mob);
        if (PlotPathing.isUnit(this.pym$plotScale)) return;
        float width = (float) (mob.getBbWidth() / this.pym$plotScale);
        float height = (float) (mob.getBbHeight() / this.pym$plotScale);
        this.entityWidth = Mth.floor(width + 1.0F);
        this.entityHeight = Mth.floor(height + 1.0F);
        this.entityDepth = Mth.floor(width + 1.0F);
    }

    @Override
    public double pym$plotScale() {
        return this.pym$plotScale;
    }
}
