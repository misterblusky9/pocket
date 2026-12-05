package com.misterblusky9.pocket.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misterblusky9.pocket.scale.PlayerSpawnScale;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Animal.class)
public abstract class BreedingOffspringScaleMixin {
    @WrapOperation(
            method = "spawnChildFromBreeding",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private void pocket$babyAtParentsScale(
            ServerLevel level, Entity baby, Operation<Void> original, ServerLevel serverLevel, Animal mate
    ) {
        PlayerSpawnScale.spawningFromParents((Animal) (Object) this, mate, () -> {
            original.call(level, baby);
            return null;
        });
    }
}
