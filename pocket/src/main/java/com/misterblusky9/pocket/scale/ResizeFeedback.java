package com.misterblusky9.pocket.scale;

import com.misterblusky9.pocket.network.ScaleRefusalPayload;
import com.misterblusky9.pym.api.PlotContents;
import com.misterblusky9.pym.api.RefusalText;
import com.misterblusky9.pym.api.ResizeResult;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class ResizeFeedback {
    public static String reason(ResizeResult result) {
        if (result.message() != null) return result.message();
        return switch (result.status()) {
            case UNAVAILABLE -> "pocket.message.sublevel_gone";
            default -> RefusalText.of("pocket.message.resize_refused", result.status());
        };
    }

    public static boolean report(Player player, ResizeResult result) {
        if (result.accepted()) return true;
        if (player == null) return false;
        String reason = reason(result);
        MutableComponent message = RefusalText.component(reason);
        if (result.status() == ResizeResult.Status.OUT_OF_BOUNDS) message.withStyle(ChatFormatting.RED);
        player.displayClientMessage(message, true);
        if (result.status() == ResizeResult.Status.OUT_OF_BOUNDS && player instanceof ServerPlayer serverPlayer) {
            ScaleRefusalPayload.send(serverPlayer, result.offender());
        }
        return false;
    }

    public static String cannotShrink(PlotContents contents) {
        return contents.hasNoShrinkBlock() ? RefusalText.of("pym.refusal.cannot_shrink", contents.noShrink()) : null;
    }

    private ResizeFeedback() {}
}
