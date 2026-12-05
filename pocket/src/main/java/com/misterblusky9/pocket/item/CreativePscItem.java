package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.config.DeviceRanges;
import com.misterblusky9.pym.api.ScaleBounds;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.List;

public final class CreativePscItem extends SelfResizeDeviceItem {
    public CreativePscItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean typesAnyScale() {
        return true;
    }

    @Override
    public ScaleBounds selectionRange(Player player) {
        return DeviceRanges.of(DeviceRanges.Device.CREATIVE_PSC);
    }

    @Override
    public boolean permitsSelection(ItemStack stack, Player player, double scale) {
        return ScaleBounds.isValid(scale);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public int getEnchantmentValue() {
        return 0;
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return false;
    }

    @Override
    public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
        return false;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
    }
}
