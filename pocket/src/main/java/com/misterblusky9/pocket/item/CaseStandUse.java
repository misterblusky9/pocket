package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.compat.Hats;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class CaseStandUse {
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack carried = event.getItemStack();
        if (event.getHand() != InteractionHand.MAIN_HAND || !PocketCaseItem.isFilled(carried)) return;
        Hats.Stand stand = Hats.get().standAt(event.getLevel(), event.getPos());
        boolean sneaking = event.getEntity().isShiftKeyDown();
        boolean sealed = PocketCaseItem.isSealed(carried);
        if (stand == null || sneaking && !sealed) return;
        if (!event.getLevel().isClientSide) {
            if (!sneaking && stand.hat() == null)
                event.getEntity().displayClientMessage(Component.translatable("pocket.case.no_helmet"), true);
            else if (sealed)
                event.getEntity().displayClientMessage(Component.translatable("pocket.case.sealed", carried.getHoverName()), true);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private CaseStandUse() {}
}
