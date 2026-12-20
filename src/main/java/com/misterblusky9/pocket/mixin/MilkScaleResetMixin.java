package com.misterblusky9.pocket.mixin;

import com.misterblusky9.pocket.effect.PlayerScaleTimer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.EffectCures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class MilkScaleResetMixin {
    @Inject(method = "removeEffectsCuredBy", at = @At("HEAD"))
    private void pocket$milkResetsScale(EffectCure cure, CallbackInfoReturnable<Boolean> cir) {
        if (cure == EffectCures.MILK && (Object) this instanceof ServerPlayer player) PlayerScaleTimer.drankMilk(player);
    }
}
