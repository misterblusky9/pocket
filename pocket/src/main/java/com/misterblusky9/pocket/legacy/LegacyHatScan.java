package com.misterblusky9.pocket.legacy;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

public final class LegacyHatScan {
    private static final int PLAYER_INTERVAL = 20;
    private static final Deque<Entity> ENTITIES = new ArrayDeque<>();

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) scan(player);
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % PLAYER_INTERVAL == 0) scan(player);
    }

    public static void scan(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!LegacyHats.isLegacyHat(stack)) continue;
            ItemStack plain = LegacyHats.convert(level, stack, give(player));
            if (plain != null) inventory.setItem(i, plain);
        }
        LegacyHatSlots.scan(player, give(player));
    }

    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (Slot slot : event.getContainer().slots) {
            if (slot.container == player.getInventory()) continue;
            ItemStack stack = slot.getItem();
            if (!LegacyHats.isLegacyHat(stack)) continue;
            ItemStack plain = LegacyHats.convert(player.serverLevel(), stack, give(player));
            if (plain != null) slot.set(plain);
        }
    }

    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        if (entity instanceof ItemEntity item && LegacyHats.isLegacyHat(item.getItem())
                || entity instanceof ItemFrame frame && LegacyHats.isLegacyHat(frame.getItem())
                || entity instanceof LivingEntity living && !(entity instanceof ServerPlayer) && wears(living))
            ENTITIES.add(entity);
    }

    private static boolean wears(LivingEntity living) {
        for (EquipmentSlot slot : EquipmentSlot.values())
            if (LegacyHats.isLegacyHat(living.getItemBySlot(slot))) return true;
        return false;
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        while (!ENTITIES.isEmpty()) {
            Entity entity = ENTITIES.poll();
            if (entity.isRemoved() || !(entity.level() instanceof ServerLevel level)) continue;
            Consumer<ItemStack> drop = stack -> entity.spawnAtLocation(stack);
            if (entity instanceof ItemEntity item) {
                ItemStack plain = LegacyHats.convert(level, item.getItem(), drop);
                if (plain != null) item.setItem(plain);
            } else if (entity instanceof ItemFrame frame) {
                ItemStack plain = LegacyHats.convert(level, frame.getItem(), drop);
                if (plain != null) frame.setItem(plain, false);
            } else if (entity instanceof LivingEntity living) {
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    ItemStack stack = living.getItemBySlot(slot);
                    if (!LegacyHats.isLegacyHat(stack)) continue;
                    ItemStack plain = LegacyHats.convert(level, stack, drop);
                    if (plain != null) living.setItemSlot(slot, plain);
                }
            }
        }
    }

    private static Consumer<ItemStack> give(ServerPlayer player) {
        return stack -> {
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        };
    }

    private LegacyHatScan() {}
}
