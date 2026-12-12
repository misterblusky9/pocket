package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.api.SchematicScale;
import com.simibubi.create.AllItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

public final class CaseTooltips {
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<Component> tooltip = event.getToolTip();
        if (tooltip.isEmpty()) return;
        if (AllItems.SCHEMATIC.isIn(stack)) {
            Double scale = SchematicScale.read(stack);
            tooltip.add(1, Component.literal(HudScaleText.compact(scale == null ? ScaleBounds.FULL : scale))
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        List<Component> lines = new ArrayList<>();
        if (PocketCaseItem.isUnique(stack)) {
            Component owner = PocketCaseItem.owner(stack);
            if (owner != null) lines.add(owner);
            PocketCaseItem.details(stack, event.getFlags().isAdvanced(), lines);
        }
        tooltip.addAll(Math.min(1, tooltip.size()), lines);
    }

    private CaseTooltips() {}
}
