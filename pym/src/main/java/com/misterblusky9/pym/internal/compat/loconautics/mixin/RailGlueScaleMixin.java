package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.lycoris.loconautics.trainphysics.glue.RailGlue;
import com.misterblusky9.pym.internal.compat.loconautics.LoconauticsCompat;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RailGlue.class, remap = false)
public abstract class RailGlueScaleMixin {
    @ModifyExpressionValue(
            method = "glueBody(Ldev/ryanhcode/sable/api/physics/PhysicsPipeline;Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Lorg/joml/Vector3dc;Lorg/joml/Vector3d;Lorg/joml/Vector3d;Lorg/joml/Vector3d;Lorg/joml/Quaterniond;Lcom/lycoris/loconautics/trainphysics/glue/RailGlue$GlueMode;Ldev/ryanhcode/sable/sublevel/ServerSubLevel;)Z",
            at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/api/physics/PhysicsPipeline;addConstraint(Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Ldev/ryanhcode/sable/api/physics/PhysicsPipelineBody;Ldev/ryanhcode/sable/api/physics/constraint/PhysicsConstraintConfiguration;)Ldev/ryanhcode/sable/api/physics/constraint/PhysicsConstraintHandle;"),
            remap = false)
    private static PhysicsConstraintHandle pym$nonConductingGuide(PhysicsConstraintHandle handle) {
        return LoconauticsCompat.guide(handle);
    }
}
