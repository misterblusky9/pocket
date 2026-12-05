package com.misterblusky9.pocket.build;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class CaseStamps {
    private static final String EPOCH = "pocket_hat_epoch";

    public static int epoch(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(EPOCH) ? data.getUnsafe().getInt(EPOCH) : 0;
    }

    public static void stampEpoch(ItemStack stack, int epoch) {
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (epoch == 0) data.remove(EPOCH);
        else data.putInt(EPOCH, epoch);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    }

    private CaseStamps() {}
}
