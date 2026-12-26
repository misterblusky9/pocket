package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.effect.ModEffects;
import com.misterblusky9.pym.api.client.ScaleReadout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.GatherEffectScreenTooltipsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

public final class ScaleTimerEffectClient {
    private static final ResourceLocation CENTERED_TILDE =
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "centered_tilde");

    private static int pausedTicks = -1;

    private static final IClientMobEffectExtensions TEXT = new IClientMobEffectExtensions() {
        @Override
        public boolean renderInventoryText(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen,
                                           GuiGraphics graphics, int x, int y, int blitOffset) {
            Minecraft minecraft = Minecraft.getInstance();
            graphics.drawString(minecraft.font, name(instance), x + 28, y + 6, 0xFFFFFF);
            Component duration = duration(instance);
            if (duration != null) graphics.drawString(minecraft.font, duration, x + 28, y + 16, 0x7F7F7F);
            return true;
        }
    };

    public static void register(IEventBus modBus) {
        modBus.addListener(ScaleTimerEffectClient::registerExtensions);
        NeoForge.EVENT_BUS.addListener(ScaleTimerEffectClient::onTooltip);
    }

    private static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerMobEffect(TEXT, ModEffects.MINI.get(), ModEffects.WUMBO.get());
    }

    private static void onTooltip(GatherEffectScreenTooltipsEvent event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (!timer(instance)) return;
        List<Component> tooltip = event.getTooltip();
        if (tooltip.isEmpty()) return;
        tooltip.set(0, name(instance));
        if (tooltip.size() < 2 || !instance.isInfiniteDuration()) return;
        Component duration = duration(instance);
        if (duration != null) tooltip.set(1, duration);
        else tooltip.remove(1);
    }

    private static boolean timer(MobEffectInstance instance) {
        return instance.getEffect().is(ModEffects.MINI.getKey()) || instance.getEffect().is(ModEffects.WUMBO.getKey());
    }

    private static Component name(MobEffectInstance instance) {
        Component base = instance.getEffect().value().getDisplayName();
        Player player = Minecraft.getInstance().player;
        if (player == null) return base;
        String size = HudScaleText.nearest(ScaleReadout.value(player));
        if (!size.startsWith("~")) return base.copy().append(" " + size);
        return base.copy().append(" ")
                .append(Component.literal("~").withStyle(style -> style.withFont(CENTERED_TILDE)))
                .append(size.substring(1));
    }

    public static void paused(int ticks) {
        pausedTicks = ticks;
    }

    private static Component duration(MobEffectInstance instance) {
        Minecraft minecraft = Minecraft.getInstance();
        float tickRate = minecraft.level == null ? 20.0F : minecraft.level.tickRateManager().tickrate();
        if (!instance.isInfiniteDuration()) return MobEffectUtil.formatDuration(instance, 1.0F, tickRate);
        if (pausedTicks < 0) return null;
        return Component.literal(StringUtil.formatTickDuration(pausedTicks, tickRate));
    }

    private ScaleTimerEffectClient() {}
}
