package com.misterblusky9.pym.internal.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misterblusky9.pym.internal.client.ParticleEmitterSource;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPacketListener.class)
public abstract class EntityEventParticleEmitterMixin {
    @WrapOperation(
            method = "handleEntityEvent",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;handleEntityEvent(B)V"))
    private void pym$particleSourceForEntityEvent(Entity entity, byte event, Operation<Void> original) {
        try (ParticleEmitterSource.Scope ignored = ParticleEmitterSource.fromEntity(entity)) {
            original.call(entity, event);
        }
    }
}
