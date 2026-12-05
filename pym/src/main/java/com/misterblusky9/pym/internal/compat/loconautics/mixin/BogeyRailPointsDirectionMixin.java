package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lycoris.loconautics.trainphysics.visual.BogeyRailPoints;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BogeyRailPoints.class, remap = false)
public abstract class BogeyRailPointsDirectionMixin {
    @WrapOperation(
            method = "railUp",
            at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/companion/math/Pose3dc;transformNormal(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"),
            remap = false)
    private static Vec3 pym$unscaleDirection(Pose3dc pose, Vec3 in, Operation<Vec3> original) {
        return TrainScale.direction(pose, original.call(pose, in));
    }
}
