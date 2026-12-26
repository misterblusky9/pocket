package com.misterblusky9.pocket.block;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

public final class ShrinkrayEncasing {
    private ShrinkrayEncasing() {}

    public static void register(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            EncasingRegistry.addVariant(AllBlocks.SHAFT.get(), ModBlocks.SHRINKRAY_ENCASED_SHAFT.get());
            EncasingRegistry.addVariant(AllBlocks.SHAFT.get(), ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_SHAFT.get());
            EncasingRegistry.addVariant(AllBlocks.COGWHEEL.get(), ModBlocks.SHRINKRAY_ENCASED_COGWHEEL.get());
            EncasingRegistry.addVariant(AllBlocks.COGWHEEL.get(), ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_COGWHEEL.get());
            EncasingRegistry.addVariant(AllBlocks.LARGE_COGWHEEL.get(), ModBlocks.SHRINKRAY_ENCASED_LARGE_COGWHEEL.get());
            EncasingRegistry.addVariant(AllBlocks.LARGE_COGWHEEL.get(), ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_LARGE_COGWHEEL.get());
            EncasingRegistry.addVariant(AllBlocks.FLUID_PIPE.get(), ModBlocks.SHRINKRAY_ENCASED_FLUID_PIPE.get());
            EncasingRegistry.addVariant(AllBlocks.FLUID_PIPE.get(), ModBlocks.PEARLESCENT_SHRINKRAY_ENCASED_FLUID_PIPE.get());
        });
    }
}
