package com.misterblusky9.pym.internal.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.misterblusky9.pym.internal.entity.PlotPathing;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Path.class)
public abstract class PlotPathNodePosMixin {
    @ModifyExpressionValue(
            method = "getEntityPosAtNode",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBbWidth()F")
    )
    private float pym$plotWidth(float width, @Local(argsOnly = true) Entity entity, @Local Node node) {
        SubLevel subLevel = PlotPathing.scaledFrame(entity);
        if (subLevel == null || Sable.HELPER.getContaining(entity.level(), node.asBlockPos()) != subLevel) return width;
        return (float) (width / PlotPathing.scaleOf(subLevel));
    }
}
