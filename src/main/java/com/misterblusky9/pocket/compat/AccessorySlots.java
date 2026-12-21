package com.misterblusky9.pocket.compat;

import com.misterblusky9.pocket.compat.accessories.AccessoriesCompat;
import com.misterblusky9.pocket.compat.curios.CuriosCompressors;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.function.Consumer;
import java.util.function.UnaryOperator;

public final class AccessorySlots {
    public static final boolean CURIOS = ModList.get().isLoaded("curios");
    public static final boolean ACCESSORIES = ModList.get().isLoaded("accessories")
            && !(CURIOS && ModList.get().isLoaded("accessories_compat_layer"));

    public static void forEach(LivingEntity entity, Consumer<ItemStack> action) {
        replace(entity, stack -> {
            action.accept(stack);
            return stack;
        });
    }

    public static void replace(LivingEntity entity, UnaryOperator<ItemStack> change) {
        if (CURIOS) CuriosCompressors.replace(entity, change);
        if (ACCESSORIES) AccessoriesCompat.replace(entity, change);
    }

    private AccessorySlots() {}
}
