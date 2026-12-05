package com.misterblusky9.pym.internal.mixin.entity;

import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misterblusky9.pym.api.ScaleBounds;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = LivingEntity.class, priority = 1500)
public abstract class SleepWakeScaleMixin {
    @TargetHandler(
            mixin = "dev.ryanhcode.sable.mixin.respawn_point.sleeping.LivingEntityMixin",
            name = "sable$stopSleeping"
    )
    @WrapOperation(
            method = "@MixinSquared:Handler",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/ryanhcode/sable/ActiveSableCompanion;projectOutOfSubLevel(Lnet/minecraft/world/level/Level;Lorg/joml/Vector3d;)Lorg/joml/Vector3d;"
            ),
            remap = false
    )
    private Vector3d pym$liftInPlotUnits(
            ActiveSableCompanion companion, Level level, Vector3d centre, Operation<Vector3d> original
    ) {
        SubLevel subLevel = Sable.HELPER.getContaining(level, centre);
        if (subLevel != null) {
            double scale = subLevel.logicalPose().scale().y();
            if (ScaleBounds.isValid(scale) && !ScaleBounds.same(scale, ScaleBounds.FULL)) {
                double half = ((LivingEntity) (Object) this).getBoundingBox().getYsize() * 0.5D;
                centre.y += half / scale - half;
            }
        }
        return original.call(companion, level, centre);
    }
}
