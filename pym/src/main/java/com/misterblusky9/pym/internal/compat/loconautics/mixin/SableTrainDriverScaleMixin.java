package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.drive.SableTrainDriver;
import com.misterblusky9.pym.internal.compat.loconautics.TrainForces;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SableTrainDriver.class, remap = false)
public abstract class SableTrainDriverScaleMixin {
    @WrapOperation(
            method = "bodyUpWorld",
            at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/companion/math/Pose3d;transformNormal(Lorg/joml/Vector3dc;Lorg/joml/Vector3d;)Lorg/joml/Vector3d;"),
            remap = false)
    private static Vector3d pym$unscaleDirection(Pose3d pose, Vector3dc in, Vector3d dst, Operation<Vector3d> original) {
        return TrainScale.direction(pose, original.call(pose, in, dst));
    }

    @WrapOperation(
            method = "applyTangentialDrive",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/drive/TrackHostMotion;pushHost(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Lorg/joml/Vector3dc;Lorg/joml/Vector3dc;)V"),
            remap = false)
    private static void pym$pushHostWithDeliveredImpulse(ServerSubLevel host, Vector3dc point, Vector3dc impulse,
                                                            Operation<Void> original,
                                                            @Local(argsOnly = true, ordinal = 0) ServerSubLevel car) {
        original.call(host, point, TrainForces.hostReaction(car, impulse));
    }

    @WrapOperation(
            method = {"seedRailVelocity", "advancePinned", "driveConstraintGlued", "readBackSpeed"},
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/SableTrain;speed()D"),
            remap = false)
    private static double pym$bodySpeed(SableTrain train, Operation<Double> original,
                                        @Local(argsOnly = true, ordinal = 0) ServerSubLevel car) {
        return original.call(train) * TrainScale.of(car);
    }

    @WrapOperation(
            method = "readBackSpeed",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/SableTrain;setSpeed(D)V"),
            remap = false)
    private static void pym$trainSpeed(SableTrain train, double speed, Operation<Void> original,
                                       @Local(argsOnly = true, ordinal = 0) ServerSubLevel car) {
        original.call(train, speed / TrainScale.of(car));
    }

    @WrapOperation(
            method = {"advancePinned", "driveConstraintGlued"},
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/drive/TrainRailAdvance;animateBogeyWheels(Lcom/lycoris/loconautics/trainphysics/SableTrain$Car;Ldev/ryanhcode/sable/sublevel/ServerSubLevel;D)V"),
            remap = false)
    private static void pym$wheelTravel(SableTrain.Car car, ServerSubLevel body, double slide, Operation<Void> original) {
        original.call(car, body, slide / TrainScale.of(body));
    }

    @WrapOperation(
            method = "applyTangentialDrive",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/SableTrain;targetSpeed()D"),
            remap = false)
    private static double pym$bodyTarget(SableTrain train, Operation<Double> original,
                                         @Local(argsOnly = true, ordinal = 0) ServerSubLevel car) {
        return original.call(train) * TrainScale.of(car);
    }

    @WrapOperation(
            method = "applyDerailedGroundDrive",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/SableTrain;wheelDrive()D"),
            remap = false)
    private static double pym$bodyWheelDrive(SableTrain train, Operation<Double> original,
                                             @Local(argsOnly = true, ordinal = 0) ServerSubLevel car) {
        return original.call(train) * TrainScale.of(car);
    }

    @WrapOperation(
            method = {"applyTangentialDrive", "applyDerailedGroundDrive"},
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/drive/TrainPropulsion;tractionAccelLimit(Lcom/lycoris/loconautics/trainphysics/SableTrain;D)D"),
            remap = false)
    private static double pym$bodyTraction(SableTrain train, double mass, Operation<Double> original,
                                           @Local(argsOnly = true, ordinal = 0) ServerSubLevel car) {
        return original.call(train, mass) * TrainScale.of(car);
    }

    @WrapOperation(
            method = "applyTangentialDrive",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/drive/TrainPropulsion;brakeLimit(Lcom/lycoris/loconautics/trainphysics/SableTrain;DD)D"),
            remap = false)
    private static double pym$bodyBraking(SableTrain train, double target, double current, Operation<Double> original,
                                          @Local(argsOnly = true, ordinal = 0) ServerSubLevel car) {
        double scale = TrainScale.of(car);
        return original.call(train, target / scale, current / scale) * scale;
    }

    @Inject(method = "onServerTick", at = @At("HEAD"), remap = false)
    private static void pym$forgetRailingScales(CallbackInfo ci) {
        TrainScale.reset();
    }
}
