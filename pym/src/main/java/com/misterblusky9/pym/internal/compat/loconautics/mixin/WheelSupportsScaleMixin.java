package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.glue.WheelSupports;
import com.misterblusky9.pym.internal.compat.loconautics.LoconauticsCompat;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = WheelSupports.class, remap = false)
public abstract class WheelSupportsScaleMixin {
    @ModifyExpressionValue(
            method = "prepare",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/glue/RailGauge;halfGauge(Lcom/simibubi/create/content/trains/track/TrackMaterial;)D"),
            remap = false)
    private static double pym$scaleHalfGauge(double halfGauge, @Local(argsOnly = true) ServerSubLevel body) {
        return halfGauge * TrainScale.of(body);
    }

    @ModifyConstant(method = "prepare", constant = @Constant(doubleValue = 0.2836D), remap = false)
    private static double pym$scaleRailheadHeight(double height, @Local(argsOnly = true) ServerSubLevel body) {
        return height * TrainScale.of(body);
    }

    @ModifyExpressionValue(
            method = "prepare",
            at = @At(value = "INVOKE", target = "Lorg/joml/Quaterniond;transform(Lorg/joml/Vector3d;)Lorg/joml/Vector3d;"),
            remap = false)
    private static Vector3d pym$worldToPlot(Vector3d offset, @Local(argsOnly = true) ServerSubLevel body) {
        return offset.div(TrainScale.of(body));
    }

    @ModifyExpressionValue(
            method = "updateJoints",
            at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/api/physics/PhysicsPipeline;addConstraint(Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Ldev/ryanhcode/sable/api/physics/constraint/PhysicsConstraintConfiguration;)Ldev/ryanhcode/sable/api/physics/constraint/PhysicsConstraintHandle;"),
            remap = false)
    private static PhysicsConstraintHandle pym$nonConductingSupport(PhysicsConstraintHandle handle) {
        return LoconauticsCompat.guide(handle);
    }
}
