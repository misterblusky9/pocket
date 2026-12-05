package com.misterblusky9.pocket.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.EffectCure;

import java.util.Set;

final class ScaleTimerEffect extends MobEffect {
    ScaleTimerEffect(int color) {
        super(MobEffectCategory.NEUTRAL, color);
    }

    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }
}
