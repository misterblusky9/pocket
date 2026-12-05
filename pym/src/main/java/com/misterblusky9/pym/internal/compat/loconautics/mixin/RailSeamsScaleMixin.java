package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.rail.RailSeams;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.track.TrackMaterial;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.createmod.catnip.data.Couple;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RailSeams.class, remap = false)
public abstract class RailSeamsScaleMixin {
    @WrapOperation(
            method = "worldDirOf",
            at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/companion/math/Pose3dc;transformNormal(Lorg/joml/Vector3dc;Lorg/joml/Vector3d;)Lorg/joml/Vector3d;"),
            remap = false)
    private static Vector3d pym$unscaleDirection(Pose3dc pose, Vector3dc in, Vector3d dst, Operation<Vector3d> original) {
        return TrainScale.direction(pose, original.call(pose, in, dst));
    }

    @Inject(method = "weld", at = @At("HEAD"), cancellable = true, remap = false)
    private static void pym$refuseCrossScaleWeld(TrackGraph graphA, TrackNode a, TrackGraph graphB, TrackNode b,
                                                    TrackMaterial material, CallbackInfoReturnable<Boolean> cir) {
        if (a != null && b != null && !TrainScale.hostsFit(a.getLocation(), b.getLocation())) cir.setReturnValue(false);
    }

    @ModifyReturnValue(method = "crossable", at = @At("RETURN"), remap = false)
    private static boolean pym$refuseCrossScaleSeam(boolean crossable,
                                                       @Local(argsOnly = true) Couple<TrackNodeLocation> crossing) {
        return crossable && TrainScale.hostsFit(crossing.getFirst(), crossing.getSecond());
    }
}
