package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.drive.DockGroups;
import com.lycoris.loconautics.trainphysics.drive.TrainRailAdvance;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TrainRailAdvance.class, remap = false)
public abstract class TrainRailAdvanceScaleMixin {
    @WrapOperation(
            method = "advanceRail(Lcom/lycoris/loconautics/trainphysics/SableTrain$Car;DLnet/minecraft/world/phys/Vec3;)V",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/drive/DockGroups;rigidGap(Lcom/lycoris/loconautics/trainphysics/SableTrain$Bogey;Lcom/lycoris/loconautics/trainphysics/SableTrain$Bogey;)D"),
            remap = false)
    private static double pym$worldRigidGap(SableTrain.Bogey bogey, SableTrain.Bogey ahead, Operation<Double> original,
                                            @Local(argsOnly = true) SableTrain.Car car) {
        double gap = original.call(bogey, ahead);
        ServerSubLevel owner = DockGroups.ownerOf(bogey, null);
        ServerSubLevel aheadOwner = DockGroups.ownerOf(ahead, null);
        if (owner != null && aheadOwner != null && owner != aheadOwner) return gap;
        return gap * TrainScale.of(owner != null ? owner : TrainScale.carBody(car));
    }
}
