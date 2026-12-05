package com.misterblusky9.pocket.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misterblusky9.pocket.scale.PlayerSpawnScale;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHook.class)
public abstract class FishingCatchScaleMixin {
    @WrapOperation(
            method = "retrieve",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean pocket$catchAtFisherScale(Level level, Entity entity, Operation<Boolean> original) {
        Entity fisher = ((FishingHook) (Object) this).getPlayerOwner();
        if (fisher == null || !(entity instanceof ExperienceOrb || entity instanceof ItemEntity)) return original.call(level, entity);
        return PlayerSpawnScale.spawningFrom(fisher, () -> original.call(level, entity));
    }
}
