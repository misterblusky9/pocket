package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lycoris.loconautics.trainphysics.spawn.RerailApproach;
import com.lycoris.loconautics.trainphysics.spawn.SableTrainSpawner;
import com.lycoris.loconautics.trainphysics.spawn.SubLevelSplitWatcher;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = {SableTrainSpawner.class, RerailApproach.class, SubLevelSplitWatcher.class}, remap = false)
public abstract class RailSearchOriginMixin {
    @WrapOperation(
            method = "*",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;containing(DDD)Lnet/minecraft/core/BlockPos;"),
            remap = false)
    private static BlockPos pym$stageSearchOrigin(double x, double y, double z, Operation<BlockPos> original) {
        return TrainScale.stageOrigin(x, y, z, original.call(x, y, z));
    }
}
