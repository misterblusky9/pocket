package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.build.BuildSites;
import com.misterblusky9.pocket.build.CarriedBuilds;
import com.misterblusky9.pocket.compat.AccessorySlots;
import com.misterblusky9.pocket.compat.Hats;
import com.misterblusky9.pocket.legacy.LegacyHats;
import com.misterblusky9.pocket.pocket.PocketedSubLevelSavedData;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class PocketRecovery {
    public enum Kind { HATS, CASES, ALL }

    enum Source { CASE, LEGACY_HAT, HAT }

    public static final Component MISSING = Component.translatable("pocket.recover.missing")
            .withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY));

    public static final String LAST_SEEN = "pocket_last_seen";
    private static final String MISSING_KEY = "pocket_data_not_found";

    public static long lastSeen(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0L : data.copyTag().getLong(LAST_SEEN);
    }

    public static boolean missing(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(MISSING_KEY);
    }

    record Lost(UUID token, ServerLevel level, Source source, ItemStack item, boolean missing, long modified) {}

    public static int open(CommandSourceStack source, Kind kind) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        player.openMenu(new SimpleMenuProvider((id, inventory, viewer) -> new LostAndFoundMenu(id, inventory, kind),
                Component.translatable("pocket.recover.title")));
        return 1;
    }

    static List<Lost> lost(MinecraftServer server, Kind kind) {
        Set<UUID> held = held(server);
        List<Lost> found = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(level);
            for (UUID token : storage.tokens()) {
                if (held.contains(token) || storage.wasDeployed(token) || CarriedBuilds.holds(token)) continue;
                CompoundTag saved = storage.peek(token);
                boolean legacy = LegacyHats.legacyPayload(saved);
                if (kind == Kind.HATS && !legacy || kind == Kind.CASES && legacy) continue;
                ItemStack item = legacy ? new ItemStack(Items.LEATHER_HELMET) : storage.carrier(token, level.registryAccess());
                boolean missing = legacy || item.isEmpty();
                if (!legacy && missing) item = PocketCaseItem.rebuild(level, token, saved);
                found.add(new Lost(token, level, legacy ? Source.LEGACY_HAT : Source.CASE, item, missing,
                        storage.modified(token)));
            }
        }
        if (kind != Kind.CASES) for (Hats.LostHat hat : Hats.get().lost(server, held))
            found.add(new Lost(hat.token(), hat.level(), Source.HAT, hat.item(), hat.missing(), hat.modified()));
        found.sort(Comparator.comparing(Lost::missing).thenComparing(Lost::modified, Comparator.reverseOrder()));
        return found;
    }

    static boolean matches(Lost lost, String search) {
        if (search.isEmpty()) return true;
        String creator = Hats.get().creator(lost.item());
        return lost.item().getHoverName().getString().toLowerCase(java.util.Locale.ROOT).contains(search)
                || creator != null && creator.toLowerCase(java.util.Locale.ROOT).contains(search)
                || lost.token().toString().startsWith(search);
    }

    static boolean stillLost(Lost lost) {
        if (lost.source() == Source.HAT) return Hats.get().stillLost(hat(lost))
                && !held(lost.level().getServer()).contains(lost.token());
        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(lost.level());
        return storage.contains(lost.token()) && !storage.wasDeployed(lost.token())
                && !CarriedBuilds.holds(lost.token()) && !held(lost.level().getServer()).contains(lost.token());
    }

    static ItemStack shown(Lost lost) {
        ItemStack shown = lost.item().copy();
        if (lost.missing()) CustomData.update(DataComponents.CUSTOM_DATA, shown, tag -> tag.putBoolean(MISSING_KEY, true));
        else if (lost.modified() > 0L) CustomData.update(DataComponents.CUSTOM_DATA, shown,
                tag -> tag.putLong(LAST_SEEN, lost.modified()));
        return shown;
    }

    static ItemStack take(Lost lost) {
        return switch (lost.source()) {
            case CASE -> lost.item().copy();
            case LEGACY_HAT -> LegacyHats.recover(lost.level(), lost.token());
            case HAT -> Hats.get().take(hat(lost));
        };
    }

    private static Hats.LostHat hat(Lost lost) {
        return new Hats.LostHat(lost.token(), lost.level(), lost.item(), lost.missing(), lost.modified());
    }

    static @Nullable Lost store(ServerLevel level, ItemStack stack, Kind kind) {
        if (!(stack.getItem() instanceof PocketCaseItem)) {
            if (kind == Kind.CASES) return null;
            Hats.LostHat hat = Hats.get().store(level, stack);
            return hat == null ? null : new Lost(hat.token(), hat.level(), Source.HAT, hat.item(), false, hat.modified());
        }
        UUID token = PocketCaseItem.token(stack);
        if (token == null || PocketCaseItem.payloadState(level, stack) != PocketCaseItem.PayloadState.AVAILABLE) return null;
        ServerLevel stored = BuildSites.storedIn(level, token);
        if (stored == null) return null;
        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(stored);
        storage.remember(token, stack, level.registryAccess());
        if (kind == Kind.HATS) return null;
        return new Lost(token, stored, Source.CASE, stack.copy(), false, storage.modified(token));
    }

    private static Set<UUID> held(MinecraftServer server) {
        Set<UUID> held = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            collect(held, player.getInventory());
            collect(held, player.getEnderChestInventory());
            collect(held, player.containerMenu.getCarried());
            AccessorySlots.forEach(player, stack -> collect(held, stack));
        }
        return held;
    }

    private static void collect(Set<UUID> held, Container container) {
        for (int i = 0; i < container.getContainerSize(); i++) collect(held, container.getItem(i));
    }

    private static void collect(Set<UUID> held, ItemStack stack) {
        UUID token = stack.getItem() instanceof PocketCaseItem ? PocketCaseItem.token(stack) : Hats.get().token(stack);
        if (token != null) held.add(token);
    }

    private PocketRecovery() {}
}
