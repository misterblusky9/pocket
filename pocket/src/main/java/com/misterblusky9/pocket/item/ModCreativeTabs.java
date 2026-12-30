package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.effect.PlayerScaleTimer;
import com.misterblusky9.pocket.fluid.ModFluids;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PocketSized.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register(
            "main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.pocket"))
                    .icon(() -> CompressionGunTank.filled(new ItemStack(ModItems.COMPRESSION_GUN.get())))
                    .displayItems((parameters, output) -> {
                        output.accept(CompressionGunTank.filled(new ItemStack(ModItems.COMPRESSION_GUN.get())));
                        output.accept(CompressionGunTank.filled(new ItemStack(ModItems.PEARLESCENT_COMPRESSION_GUN.get())));
                        output.accept(ModItems.CREATIVE_SHRINK_RAY.get());
                        output.accept(ModItems.CREATIVE_PSC.get());
                        output.accept(CompressionGunTank.levitite().getBucket());
                        output.accept(ModFluids.WARPED_OIL_BUCKET.get());
                        output.accept(ModFluids.WARPED_OIL_BOTTLE.get());
                        output.accept(ModFluids.WARPED_PULP.get());
                        output.accept(ModItems.GLUE_GUN.get());
                        output.accept(ModItems.POCKET_KNIFE.get());
                        output.accept(ModItems.GIANT_POCKET_KNIFE.get());
                        output.accept(ModItems.MAGNIFYING_GLASS.get());

                        output.accept(ModItems.EMPTY_BOX.get());
                        output.accept(ModItems.CREATIVE_POCKET_CASE.get());
                        output.accept(ModItems.DISPLAY_BOTTLE.get());
                        output.accept(ModItems.BRASS_DISPLAY_CASE.get());
                        output.accept(ModItems.BRASS_DISPLAY_PLATE.get());

                        output.accept(ModItems.SUBSPACE_COMPRESSOR_CORE.get());
                        output.accept(ModItems.SHRINKRAY_CONTROLS.get());
                        output.accept(ModItems.MOUNTED_COMPRESSION_CANNON_BASE.get());
                        output.accept(ModItems.MOUNTED_COMPRESSION_CANNON_BARREL.get());
                        output.accept(ModItems.SHRINKPAD.get());
                        output.accept(ModItems.SHRINKPAD_LENS.get());
                        output.accept(ModItems.SHRINKRAY_CASING.get());
                        output.accept(ModItems.PEARLESCENT_SHRINKRAY_CASING.get());

                        output.accept(ModItems.PORTABLE_SUBSPACE_COMPRESSOR.get());
                        output.accept(ModItems.SWITCH_BEARING.get());
                        output.accept(ModItems.HELM_BEARING.get());
                        output.accept(ModItems.SWITCH_PISTON.get());
                        output.accept(ModItems.FLEXIBLE_COUPLING.get());
                        output.accept(ModItems.FLEXIBLE_SHAFT.get());

                        output.accept(ModItems.BLUEPRINT_CASING.get());
                        output.accept(ModItems.COPYCAT_FACADE.get());

                        parameters.holders().lookup(Registries.ENCHANTMENT)
                                .flatMap(enchantments -> enchantments.get(PlayerScaleTimer.SUBSPACE_SEAL))
                                .ifPresent(seal -> output.accept(
                                        EnchantedBookItem.createForEnchantment(new EnchantmentInstance(seal, 1))));
                    })
                    .build()
    );

    private ModCreativeTabs() {}
}
