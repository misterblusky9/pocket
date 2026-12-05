package com.misterblusky9.pocket.effect;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, PocketSized.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> MINI = EFFECTS.register("mini", () -> new ScaleTimerEffect(0x6FB7E8));
    public static final DeferredHolder<MobEffect, MobEffect> WUMBO = EFFECTS.register("wumbo", () -> new ScaleTimerEffect(0xE8894F));

    private ModEffects() {}
}
