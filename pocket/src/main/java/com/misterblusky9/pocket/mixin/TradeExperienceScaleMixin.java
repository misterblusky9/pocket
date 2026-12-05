package com.misterblusky9.pocket.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misterblusky9.pocket.scale.PlayerSpawnScale;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({Villager.class, WanderingTrader.class})
public abstract class TradeExperienceScaleMixin {
    @WrapOperation(
            method = "rewardTradeXp",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean pocket$tradeXpAtTraderScale(Level level, Entity entity, Operation<Boolean> original) {
        return PlayerSpawnScale.spawningFrom((Entity) (Object) this, () -> original.call(level, entity));
    }
}
