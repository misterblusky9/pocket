package com.misterblusky9.pym.internal.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.internal.client.ParticleEmitterSource;
import com.misterblusky9.pym.internal.client.ParticleMotionScale;
import com.misterblusky9.pym.internal.client.ParticleScalePolicy;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.HugeExplosionSeedParticle;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HugeExplosionSeedParticle.class)
public abstract class ExplosionSeedScaleMixin {
    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void pym$puffsAtSeedScale(
            ClientLevel level, ParticleOptions options,
            double x, double y, double z, double xd, double yd, double zd,
            Operation<Void> original
    ) {
        double scale = ((ParticleMotionScale.Carrier) this).pym$getEmissionScale();
        if (!ParticleScalePolicy.valid(scale) || ScaleBounds.same(scale, ScaleBounds.FULL)) {
            original.call(level, options, x, y, z, xd, yd, zd);
            return;
        }
        ParticleMotionAccessor seed = (ParticleMotionAccessor) this;
        double cx = seed.pym$getX();
        double cy = seed.pym$getY();
        double cz = seed.pym$getZ();
        try (ParticleEmitterSource.Scope ignored = ParticleEmitterSource.push(scale)) {
            original.call(level, options,
                    cx + (x - cx) * scale, cy + (y - cy) * scale, cz + (z - cz) * scale,
                    xd, yd, zd);
        }
    }
}
