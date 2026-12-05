package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.fx.SableTrainParticles;
import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.internal.client.ParticleEmitterSource;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlockEntity;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SableTrainParticles.class, remap = false)
public abstract class SableTrainParticlesScaleMixin {
    @Unique
    private static Vec3 pym$anchor;

    @WrapMethod(method = "tick", remap = false)
    private void pym$emitAtTrainScale(Minecraft mc, ClientSubLevel sub, Operation<Void> original) {
        try (ParticleEmitterSource.Scope ignored = ParticleEmitterSource.push(ParticleEmitterSource.scaleOf(sub))) {
            original.call(mc, sub);
        } finally {
            pym$anchor = null;
        }
    }

    @WrapOperation(
            method = "railFrame",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/fx/SableTrainParticles;bogeyCenter(Ldev/ryanhcode/sable/sublevel/ClientSubLevel;Lcom/simibubi/create/content/trains/bogey/AbstractBogeyBlockEntity;)Lnet/minecraft/world/phys/Vec3;"),
            remap = false)
    private static Vec3 pym$frameAnchor(ClientSubLevel sub, AbstractBogeyBlockEntity bogey, Operation<Vec3> original) {
        pym$anchor = original.call(sub, bogey);
        return pym$anchor;
    }

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/fx/SableTrainParticles;bogeyCenter(Ldev/ryanhcode/sable/sublevel/ClientSubLevel;Lcom/simibubi/create/content/trains/bogey/AbstractBogeyBlockEntity;)Lnet/minecraft/world/phys/Vec3;"),
            remap = false)
    private Vec3 pym$dustAnchor(ClientSubLevel sub, AbstractBogeyBlockEntity bogey, Operation<Vec3> original) {
        pym$anchor = original.call(sub, bogey);
        return pym$anchor;
    }

    @WrapOperation(
            method = {"emitCorners", "emitSlipArc"},
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/fx/SableTrainParticles;emit(Lnet/minecraft/client/Minecraft;Ldev/ryanhcode/sable/sublevel/ClientSubLevel;Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"),
            remap = false)
    private static void pym$sparkAtBogey(Minecraft mc, ClientSubLevel sub, ParticleOptions options,
                                         double x, double y, double z, double vx, double vy, double vz,
                                         Operation<Void> original) {
        Vec3 at = pym$around(pym$anchor, x, y, z);
        original.call(mc, sub, options, at.x, at.y, at.z, vx, vy, vz);
    }

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/fx/SableTrainParticles;emit(Lnet/minecraft/client/Minecraft;Ldev/ryanhcode/sable/sublevel/ClientSubLevel;Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V", ordinal = 0),
            remap = false)
    private void pym$smokeAtBody(Minecraft mc, ClientSubLevel sub, ParticleOptions options,
                                 double x, double y, double z, double vx, double vy, double vz,
                                 Operation<Void> original, @Local(ordinal = 0) Vector3d pos) {
        Vec3 at = pym$around(new Vec3(pos.x, pos.y, pos.z), x, y, z);
        original.call(mc, sub, options, at.x, at.y, at.z, vx, vy, vz);
    }

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/fx/SableTrainParticles;emit(Lnet/minecraft/client/Minecraft;Ldev/ryanhcode/sable/sublevel/ClientSubLevel;Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V", ordinal = 1),
            remap = false)
    private void pym$dustAtBogey(Minecraft mc, ClientSubLevel sub, ParticleOptions options,
                                 double x, double y, double z, double vx, double vy, double vz,
                                 Operation<Void> original) {
        Vec3 at = pym$around(pym$anchor, x, y, z);
        original.call(mc, sub, options, at.x, at.y, at.z, vx, vy, vz);
    }

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"),
            remap = false)
    private Vec3 pym$worldDrift(Vec3 motion, double factor, Operation<Vec3> original) {
        return original.call(motion, factor / pym$scale());
    }

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lorg/joml/Vector3d;length()D"),
            remap = false)
    private double pym$trainLengthsMoved(Vector3d motion, Operation<Double> original) {
        return original.call(motion) / pym$scale();
    }

    @Unique
    private static double pym$scale() {
        double scale = ParticleEmitterSource.currentScale();
        return ScaleBounds.isValid(scale) ? scale : 1.0D;
    }

    @Unique
    private static Vec3 pym$around(Vec3 anchor, double x, double y, double z) {
        double scale = pym$scale();
        if (anchor == null || scale == 1.0D) return new Vec3(x, y, z);
        return new Vec3(anchor.x + (x - anchor.x) * scale, anchor.y + (y - anchor.y) * scale, anchor.z + (z - anchor.z) * scale);
    }
}
