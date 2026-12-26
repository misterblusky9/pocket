package com.misterblusky9.pocket.ponder;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.item.ModItems;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import com.simibubi.create.infrastructure.ponder.scenes.BeltScenes;
import com.simibubi.create.infrastructure.ponder.scenes.KineticsScenes;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public final class PocketPonderPlugin implements PonderPlugin {
    public static final ResourceLocation SUBSPACE_TECH =
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "subspace_tech");

    @Override
    public String getModId() {
        return PocketSized.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(
                ModItems.CREATIVE_SHRINK_RAY.getId(),
                ModItems.COMPRESSION_GUN.getId(),
                ModItems.PEARLESCENT_COMPRESSION_GUN.getId()
        ).addStoryBoard("scaling_simulated_contraptions", PocketPonderScenes::scaling);

        PonderScripts.register(helper);

        helper.forComponents(ModItems.BLUEPRINT_CASING.getId())
                .addStoryBoard(ResourceLocation.fromNamespaceAndPath("create", "shaft/encasing"), KineticsScenes::shaftsCanBeEncased)
                .addStoryBoard(ResourceLocation.fromNamespaceAndPath("create", "belt/encasing"), BeltScenes::beltsCanBeEncased);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(SUBSPACE_TECH)
                .addToIndex()
                .item(ModItems.SUBSPACE_COMPRESSOR_CORE.get())
                .title("Subspace Tech")
                .description("Machines that shrink and grow things")
                .register();

        helper.addToTag(SUBSPACE_TECH)
                .add(ModItems.SUBSPACE_COMPRESSOR_CORE.getId())
                .add(ModItems.PEARLESCENT_SUBSPACE_COMPRESSOR_CORE.getId())
                .add(ModItems.MOUNTED_COMPRESSION_CANNON_BASE.getId())
                .add(ModItems.PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BASE.getId())
                .add(ModItems.MOUNTED_COMPRESSION_CANNON_BARREL.getId())
                .add(ModItems.PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BARREL.getId())
                .add(ModItems.SHRINKPAD.getId())
                .add(ModItems.PEARLESCENT_SHRINKPAD.getId())
                .add(ModItems.SHRINKRAY_CONTROLS.getId())
                .add(ModItems.PEARLESCENT_SHRINKRAY_CONTROLS.getId())
                .add(ModItems.COMPRESSION_GUN.getId())
                .add(ModItems.PEARLESCENT_COMPRESSION_GUN.getId())
                .add(ModItems.CREATIVE_SHRINK_RAY.getId());

        helper.addToTag(AllCreatePonderTags.DECORATION).add(ModItems.BLUEPRINT_CASING.getId());
    }
}
