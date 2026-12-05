package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.rail.RailCarriage;
import com.lycoris.loconautics.trainphysics.rail.RailEdgeSearch;
import com.lycoris.loconautics.trainphysics.spawn.SableTrainSpawner;
import com.misterblusky9.pym.internal.compat.loconautics.LoconauticsCompat;
import com.misterblusky9.pym.internal.compat.loconautics.LoconauticsRailAccess;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Predicate;

@Mixin(value = SableTrainSpawner.class, remap = false)
public abstract class SableTrainSpawnerScaleMixin {
    private static final String FIND_RAIL_BELOW = "findRailBelow(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/Vec3;ZLjava/util/function/Predicate;)Lcom/lycoris/loconautics/trainphysics/spawn/SableTrainSpawner$TrackHit;";

    @Inject(method = FIND_RAIL_BELOW, at = @At("HEAD"), remap = false)
    private static void pym$beginRailSearch(ServerLevel level, BlockPos origin, Vec3 look, boolean hanging,
                                               Predicate<?> accepts, CallbackInfoReturnable<?> cir) {
        TrainScale.beginSearch(level, origin);
    }

    @Inject(method = FIND_RAIL_BELOW, at = @At("RETURN"), remap = false)
    private static void pym$endRailSearch(ServerLevel level, BlockPos origin, Vec3 look, boolean hanging,
                                             Predicate<?> accepts, CallbackInfoReturnable<?> cir) {
        TrainScale.endSearch();
    }

    @WrapOperation(
            method = FIND_RAIL_BELOW,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"),
            remap = false)
    private static Vec3 pym$exactSearchOrigin(Vec3i block, Operation<Vec3> original) {
        return block instanceof BlockPos pos ? TrainScale.searchOrigin(pos) : original.call(block);
    }

    @WrapOperation(
            method = "scanRailBelow",
            at = @At(value = "INVOKE", target = "Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"),
            remap = false)
    private static boolean pym$trackScaleFits(Predicate<Object> accepts, Object material, Operation<Boolean> original,
                                                 @Local(argsOnly = true) ServerLevel level,
                                                 @Local BlockPos.MutableBlockPos pos) {
        return original.call(accepts, material) && TrainScale.searchAccepts(TrainScale.railingAt(level, pos));
    }

    @WrapOperation(
            method = "edgeRailBelow",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/rail/RailEdgeSearch;nearest(Lnet/minecraft/resources/ResourceKey;Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;DDZLjava/util/function/Predicate;)Lcom/lycoris/loconautics/trainphysics/rail/RailEdgeSearch$Found;"),
            remap = false)
    private static RailEdgeSearch.Found pym$edgeScaleFits(ResourceKey<Level> dimension, ServerSubLevel host, Vec3 origin,
                                                             Vec3 look, double radius, double depth, boolean hanging,
                                                             Predicate<?> accepts, Operation<RailEdgeSearch.Found> original) {
        RailEdgeSearch.Found found = original.call(dimension, host, origin, look, radius, depth, hanging, accepts);
        return found == null || TrainScale.searchAccepts(TrainScale.railingAt(found.location())) ? found : null;
    }

    @WrapMethod(method = "squareUpForDisassembly", remap = false)
    private static void pym$squareUpAtCarScale(ServerLevel level, SableTrain train, ServerSubLevel sub, BlockPos stationPos,
                                                  Operation<Void> original) {
        TrainScale.enterCar(sub);
        try {
            original.call(level, train, sub, stationPos);
        } finally {
            TrainScale.exitCar();
        }
    }

    @WrapMethod(method = "bogeySeats", remap = false)
    private static List<?> pym$seatAtCarScale(ServerLevel level, ServerSubLevel sub, SableTrain train,
                                                 Operation<List<?>> original) {
        TrainScale.enterCar(sub);
        try {
            return original.call(level, sub, train);
        } finally {
            TrainScale.exitCar();
        }
    }

    @WrapMethod(method = "trackUnderRailedBogey", remap = false)
    private static boolean pym$trackUnderAtCarScale(SableTrain train, ServerSubLevel sub, Operation<Boolean> original) {
        TrainScale.enterCar(sub);
        try {
            return original.call(train, sub);
        } finally {
            TrainScale.exitCar();
        }
    }

    @WrapMethod(method = "reseatOnRail", remap = false)
    private static boolean pym$reseatAtCarScale(SableTrain train, ServerSubLevel sub, Operation<Boolean> original) {
        TrainScale.enterCar(sub);
        try {
            return original.call(train, sub);
        } finally {
            TrainScale.exitCar();
        }
    }

    @WrapMethod(method = "railUnderBogey", remap = false)
    private static RailCarriage pym$railUnderAtCarScale(ServerLevel level, ServerSubLevel sub, SableTrain.Bogey bogey,
                                                          Vec3 forward, Operation<RailCarriage> original) {
        TrainScale.enterCar(sub);
        try {
            return original.call(level, sub, bogey, forward);
        } finally {
            TrainScale.exitCar();
        }
    }

    @Inject(method = "seatFitsBogey", at = @At("HEAD"), cancellable = true, remap = false)
    private static void pym$seatFitsTrackScale(ServerLevel level, ServerSubLevel sub, SableTrain.Bogey bogey,
                                               RailCarriage rail, Vec3 forward, double maxLateral,
                                               CallbackInfoReturnable<Boolean> cir) {
        if ((Object) rail instanceof LoconauticsRailAccess access && !LoconauticsCompat.fitsScale(sub, access)) cir.setReturnValue(false);
    }

    @ModifyVariable(method = "seatFitsBogey", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private static double pym$scaleLateralTolerance(double maxLateral, @Local(argsOnly = true) ServerSubLevel sub) {
        return maxLateral * TrainScale.of(sub);
    }

    @ModifyConstant(method = "seatFitsBogey", constant = @Constant(doubleValue = -0.15D), remap = false)
    private static double pym$scaleMinDrop(double drop, @Local(argsOnly = true) ServerSubLevel sub) {
        return drop * TrainScale.of(sub);
    }

    @ModifyConstant(method = "seatFitsBogey", constant = @Constant(doubleValue = 1.5D), remap = false)
    private static double pym$scaleMaxDrop(double drop, @Local(argsOnly = true) ServerSubLevel sub) {
        return drop * TrainScale.of(sub);
    }
}
