package com.misterblusky9.pocket.sound;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, PocketSized.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> COG_SPINUP = sound("compression_cannon.cog_spinup");
    public static final DeferredHolder<SoundEvent, SoundEvent> COG_LOOP = sound("compression_cannon.cog_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> COG_SPINDOWN_100 = sound("compression_cannon.cog_spindown_100");
    public static final DeferredHolder<SoundEvent, SoundEvent> COG_SPINDOWN_75 = sound("compression_cannon.cog_spindown_75");
    public static final DeferredHolder<SoundEvent, SoundEvent> COG_SPINDOWN_50 = sound("compression_cannon.cog_spindown_50");
    public static final DeferredHolder<SoundEvent, SoundEvent> COG_SPINDOWN_25 = sound("compression_cannon.cog_spindown_25");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM_HUM = sound("compression_cannon.beam_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWEEP = sound("compression_cannon.sweep");
    public static final DeferredHolder<SoundEvent, SoundEvent> ACQUIRE = sound("compression_cannon.acquire");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESIZE_SHRINK = sound("compression_cannon.resize_shrink");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESIZE_GROW = sound("compression_cannon.resize_grow");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, name)));
    }
}
