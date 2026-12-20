package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.block.ModBlocks;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

public final class ShrinkrayCasingModel {
    public static final CTSpriteShiftEntry SHIFT = omni("shrinkray_casing");
    public static final CTSpriteShiftEntry PEARLESCENT_SHIFT = omni("pearlescent_shrinkray_casing");

    private static CTSpriteShiftEntry omni(String name) {
        return CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/" + name),
                ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "block/" + name + "_connected"));
    }

    public static void init() {}

    public static void registerConnectivity(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CreateClient.CASING_CONNECTIVITY.makeCasing(ModBlocks.SHRINKRAY_CASING.get(), SHIFT);
            CreateClient.CASING_CONNECTIVITY.makeCasing(ModBlocks.PEARLESCENT_SHRINKRAY_CASING.get(), PEARLESCENT_SHIFT);
        });
    }

    public static void swap(ModelEvent.ModifyBakingResult event) {
        BlueprintCasingModel.wrap(event, ModBlocks.SHRINKRAY_CASING.get(), new EncasedCTBehaviour(SHIFT));
        BlueprintCasingModel.wrap(event, ModBlocks.PEARLESCENT_SHRINKRAY_CASING.get(), new EncasedCTBehaviour(PEARLESCENT_SHIFT));
    }

    private ShrinkrayCasingModel() {}
}
