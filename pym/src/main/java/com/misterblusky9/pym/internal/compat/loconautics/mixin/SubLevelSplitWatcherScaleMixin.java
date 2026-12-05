package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.rail.RailCarriage;
import com.lycoris.loconautics.trainphysics.spawn.SubLevelSplitWatcher;
import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackGraph;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(value = SubLevelSplitWatcher.class, remap = false)
public abstract class SubLevelSplitWatcherScaleMixin {
    @WrapMethod(method = "idleBogeysOnRail", remap = false)
    private static Set<BlockPos> pym$idleAtCarScale(SableTrain train, Operation<Set<BlockPos>> original) {
        TrainScale.enterTrain(train);
        try {
            return original.call(train);
        } finally {
            TrainScale.exitCar();
        }
    }

    @Inject(method = {"seatAdopted", "scanCar"}, at = @At("HEAD"), remap = false)
    private static void pym$adoptAtCarScale(CallbackInfoReturnable<?> cir,
                                               @Local(argsOnly = true, ordinal = 0) ServerSubLevel sub) {
        TrainScale.enterCar(sub);
    }

    @Inject(method = {"seatAdopted", "scanCar"}, at = @At("RETURN"), remap = false)
    private static void pym$adoptedAtCarScale(CallbackInfoReturnable<?> cir) {
        TrainScale.exitCar();
    }

    @WrapOperation(
            method = "scanCar",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/rail/RailCarriage;seededAt(Lcom/simibubi/create/content/trains/entity/TravellingPoint;Lcom/simibubi/create/content/trains/graph/TrackGraph;Lnet/minecraft/world/phys/Vec3;DD)Lcom/lycoris/loconautics/trainphysics/rail/RailCarriage;"),
            remap = false)
    private static RailCarriage pym$localSpan(TravellingPoint seed, TrackGraph graph, Vec3 up, double spacing, double speed,
                                              Operation<RailCarriage> original,
                                              @Local(argsOnly = true, ordinal = 0) ServerSubLevel sub) {
        double scale = TrainScale.of(sub);
        double local = spacing > 1.0D && scale != ScaleBounds.FULL ? Math.max(1.0D, spacing / scale) : spacing;
        return original.call(seed, graph, up, local, speed);
    }
}
