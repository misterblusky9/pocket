package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lycoris.loconautics.content.turntablebearing.TurntableBearingBlockEntity;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import dev.ryanhcode.sable.companion.math.Pose3d;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TurntableBearingBlockEntity.class, remap = false)
public abstract class TurntableBearingDirectionMixin {
    @WrapOperation(
            method = "toWorld",
            at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/companion/math/Pose3d;transformNormal(Lorg/joml/Vector3dc;Lorg/joml/Vector3d;)Lorg/joml/Vector3d;"),
            remap = false)
    private Vector3d pym$unscaleDirection(Pose3d pose, Vector3dc in, Vector3d dst, Operation<Vector3d> original) {
        return TrainScale.direction(pose, original.call(pose, in, dst));
    }
}
