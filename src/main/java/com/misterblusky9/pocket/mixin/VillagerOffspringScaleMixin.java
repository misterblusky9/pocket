package com.misterblusky9.pocket.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misterblusky9.pocket.scale.PlayerSpawnScale;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.behavior.VillagerMakeLove;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VillagerMakeLove.class)
public abstract class VillagerOffspringScaleMixin {
    @WrapOperation(
            method = "breed",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private void pocket$babyAtParentsScale(
            ServerLevel level, Entity baby, Operation<Void> original,
            ServerLevel serverLevel, Villager parent, Villager partner
    ) {
        PlayerSpawnScale.spawningFromParents(parent, partner, () -> {
            original.call(level, baby);
            return null;
        });
    }
}
