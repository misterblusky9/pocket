package com.misterblusky9.pocket.legacy;

import com.misterblusky9.pocket.compat.AccessorySlots;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

final class LegacyHatSlots {
    static void scan(ServerPlayer player, Consumer<ItemStack> give) {
        AccessorySlots.replace(player, stack -> {
            if (!LegacyHats.isLegacyHat(stack)) return stack;
            ItemStack plain = LegacyHats.convert(player.serverLevel(), stack, give);
            return plain == null ? stack : plain;
        });
    }

    private LegacyHatSlots() {}
}
