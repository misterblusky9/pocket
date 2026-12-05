package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.glue.RailSnap;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RailSnap.class, remap = false)
public abstract class RailSnapScaleMixin {
    @WrapOperation(
            method = "anchorTo",
            at = @At(value = "INVOKE", target = "Lorg/joml/Quaterniond;transform(Lorg/joml/Vector3d;)Lorg/joml/Vector3d;"),
            remap = false)
    private static Vector3d pym$scaleAnchorOffset(Quaterniond orientation, Vector3d offset, Operation<Vector3d> original,
                                                     @Local(argsOnly = true) ServerSubLevel sub) {
        return original.call(orientation, TrainScale.lengthen(sub, offset));
    }
}
