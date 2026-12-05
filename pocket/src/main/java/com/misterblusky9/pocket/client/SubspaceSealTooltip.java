package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.GatherSkippedAttributeTooltipsEvent;

@EventBusSubscriber(modid = PocketSized.MOD_ID, value = Dist.CLIENT)
public final class SubspaceSealTooltip {
    private static final ResourceLocation MODIFIER = ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "enchantment.subspace_seal");
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    @SubscribeEvent
    public static void skipOtherSlots(GatherSkippedAttributeTooltipsEvent event) {
        EquipmentSlot worn = slotOf(event.getStack());
        if (worn == null) return;
        for (EquipmentSlot slot : ARMOR) {
            if (slot != worn) event.skipId(MODIFIER.withSuffix("/" + slot.getSerializedName()));
        }
    }

    private static EquipmentSlot slotOf(ItemStack stack) {
        if (stack.isEmpty()) return null;
        EquipmentSlot slot = stack.getItem().getEquipmentSlot(stack);
        if (slot != null) return slot;
        Equipable equipable = Equipable.get(stack);
        return equipable == null ? null : equipable.getEquipmentSlot();
    }

    private SubspaceSealTooltip() {}
}
