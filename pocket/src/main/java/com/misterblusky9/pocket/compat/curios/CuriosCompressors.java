package com.misterblusky9.pocket.compat.curios;

import com.misterblusky9.pocket.item.PersonalCompressors;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.function.UnaryOperator;

public final class CuriosCompressors {
    public static @Nullable ItemStack find(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.findFirstCurio(PersonalCompressors::is))
                .map(SlotResult::stack)
                .orElse(null);
    }

    public static void replace(LivingEntity entity, UnaryOperator<ItemStack> change) {
        CuriosApi.getCuriosInventory(entity).ifPresent(inventory -> {
            for (ICurioStacksHandler handler : inventory.getCurios().values()) {
                for (int i = 0; i < handler.getSlots(); i++) {
                    ItemStack worn = handler.getStacks().getStackInSlot(i);
                    ItemStack changed = change.apply(worn);
                    if (changed != worn) handler.getStacks().setStackInSlot(i, changed);
                    ItemStack cosmetic = handler.getCosmeticStacks().getStackInSlot(i);
                    changed = change.apply(cosmetic);
                    if (changed != cosmetic) handler.getCosmeticStacks().setStackInSlot(i, changed);
                }
            }
        });
    }

    private CuriosCompressors() {}
}
