package com.misterblusky9.pym.internal.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.internal.entity.ScaledParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class PlayerAttackParticleScaleMixin {
    @WrapOperation(
            method = "attack",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"))
    private int pym$hitParticlesAtTargetScale(
            ServerLevel level, ParticleOptions type,
            double x, double y, double z, int count,
            double dx, double dy, double dz, double speed,
            Operation<Integer> original, Entity target
    ) {
        return ScaledParticles.send(level, Pym.entities().scaleOf(target), type, x, y, z, count, dx, dy, dz, speed);
    }

    @WrapOperation(
            method = "sweepAttack",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"))
    private int pym$sweepAtPlayerScale(
            ServerLevel level, ParticleOptions type,
            double x, double y, double z, int count,
            double dx, double dy, double dz, double speed,
            Operation<Integer> original
    ) {
        Player self = (Player) (Object) this;
        double scale = Pym.entities().scaleOf(self);
        double px = self.getX() + (x - self.getX()) * scale;
        double pz = self.getZ() + (z - self.getZ()) * scale;
        return ScaledParticles.send(level, scale, type, px, y, pz, count, dx, dy, dz, speed);
    }
}
