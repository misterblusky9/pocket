package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.item.ModItems;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.List;
import java.util.Locale;

public final class PocketItemTooltips {
    private static final String PSC_KEY_LINE = "item.pocket.self_resize_device.tooltip.condition4";
    private static final String CREATIVE_PSC_KEY_LINE = "item.pocket.creative_psc.tooltip.condition4";
    private static final String GLUE_ROTATE_LINE = "item.pocket.glue_gun.tooltip.condition4";
    private static final String GUN_TOGGLE_LINE = "item.pocket.compression_gun.tooltip.condition2";
    private static final String PEARLESCENT_TOGGLE_LINE = "item.pocket.pearlescent_compression_gun.tooltip.condition2";

    public static void register(FMLClientSetupEvent event) {
        describe(ModItems.CREATIVE_SHRINK_RAY.get(), FontHelper.Palette.PURPLE);
        describe(ModItems.COMPRESSION_GUN.get(), FontHelper.Palette.STANDARD_CREATE,
                context -> showBoundKey(context.getToolTip(), PocketKeys.COMPRESSION_CANNON_TOGGLE, GUN_TOGGLE_LINE));
        describe(ModItems.PEARLESCENT_COMPRESSION_GUN.get(), FontHelper.Palette.STANDARD_CREATE,
                context -> showBoundKey(context.getToolTip(), PocketKeys.COMPRESSION_CANNON_TOGGLE, PEARLESCENT_TOGGLE_LINE));
        describe(ModItems.SELF_RESIZE_DEVICE.get(), FontHelper.Palette.STANDARD_CREATE,
                context -> showBoundKey(context.getToolTip(), PocketKeys.PERSONAL_COMPRESSOR, PSC_KEY_LINE));
        describe(ModItems.CREATIVE_PSC.get(), FontHelper.Palette.PURPLE,
                context -> showBoundKey(context.getToolTip(), PocketKeys.PERSONAL_COMPRESSOR, CREATIVE_PSC_KEY_LINE));
        describe(ModItems.GLUE_GUN.get(), FontHelper.Palette.STANDARD_CREATE,
                context -> showBoundKey(context.getToolTip(), PocketKeys.WELD_ROTATE, GLUE_ROTATE_LINE));
        describe(ModItems.POCKET_KNIFE.get(), FontHelper.Palette.STANDARD_CREATE);
        describeLike(ModItems.GIANT_POCKET_KNIFE.get(), ModItems.POCKET_KNIFE.get());
        TooltipModifier.REGISTRY.register(ModItems.SUBSPACE_COMPRESSOR_CORE.get(),
                TooltipModifier.mapNull(KineticStats.create(ModItems.SUBSPACE_COMPRESSOR_CORE.get())));
        TooltipModifier.REGISTRY.register(ModItems.PEARLESCENT_SUBSPACE_COMPRESSOR_CORE.get(),
                TooltipModifier.mapNull(KineticStats.create(ModItems.PEARLESCENT_SUBSPACE_COMPRESSOR_CORE.get())));
        describe(ModItems.MOUNTED_COMPRESSION_CANNON_BASE.get(), FontHelper.Palette.STANDARD_CREATE);
        describe(ModItems.MOUNTED_COMPRESSION_CANNON_BARREL.get(), FontHelper.Palette.STANDARD_CREATE);
        describe(ModItems.SHRINKPAD.get(), FontHelper.Palette.STANDARD_CREATE);
        describe(ModItems.SHRINKRAY_CONTROLS.get(), FontHelper.Palette.STANDARD_CREATE);
        describeLike(ModItems.PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BASE.get(), ModItems.MOUNTED_COMPRESSION_CANNON_BASE.get());
        describeLike(ModItems.PEARLESCENT_MOUNTED_COMPRESSION_CANNON_BARREL.get(), ModItems.MOUNTED_COMPRESSION_CANNON_BARREL.get());
        describeLike(ModItems.PEARLESCENT_SHRINKPAD.get(), ModItems.SHRINKPAD.get());
        describeLike(ModItems.PEARLESCENT_SHRINKRAY_CONTROLS.get(), ModItems.SHRINKRAY_CONTROLS.get());
    }

    private static void describeLike(Item item, Item original) {
        ItemDescription.referKey(item, () -> original);
        describe(item, FontHelper.Palette.STANDARD_CREATE);
    }

    private static void describe(Item item, FontHelper.Palette palette) {
        describe(item, palette, TooltipModifier.EMPTY);
    }

    private static void describe(Item item, FontHelper.Palette palette, TooltipModifier after) {
        TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, palette).andThen(after));
    }

    private static void showBoundKey(List<Component> tooltip, KeyMapping mapping, String line) {
        if (mapping.isUnbound()) return;
        String placeholder = I18n.get(line);
        for (int i = 0; i < tooltip.size(); i++) {
            if (tooltip.get(i).getString().equals(placeholder)) {
                String key = mapping.getTranslatedKeyMessage().getString();
                tooltip.set(i, Component.translatable(line + ".bound", key.toUpperCase(Locale.ROOT))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }

    private PocketItemTooltips() {}
}
