package com.misterblusky9.pocket.compat.accessories;

import com.misterblusky9.pocket.item.PersonalCompressors;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.AccessoriesContainer;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;
import java.util.function.UnaryOperator;

public final class AccessoriesCompat {
    public static void replace(LivingEntity entity, UnaryOperator<ItemStack> change) {
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        if (capability == null) return;
        for (AccessoriesContainer container : capability.getContainers().values()) {
            for (int i = 0; i < container.getSize(); i++) {
                ItemStack worn = container.getAccessories().getItem(i);
                ItemStack changed = change.apply(worn);
                if (changed != worn) container.getAccessories().setItem(i, changed);
                ItemStack cosmetic = container.getCosmeticAccessories().getItem(i);
                changed = change.apply(cosmetic);
                if (changed != cosmetic) container.getCosmeticAccessories().setItem(i, changed);
            }
        }
    }

    public static @Nullable ItemStack findCompressor(Player player) {
        AccessoriesCapability capability = AccessoriesCapability.get(player);
        if (capability == null) return null;
        SlotEntryReference found = capability.getFirstEquipped((Predicate<ItemStack>) PersonalCompressors::is);
        return found == null ? null : found.stack();
    }

    private AccessoriesCompat() {}
}
