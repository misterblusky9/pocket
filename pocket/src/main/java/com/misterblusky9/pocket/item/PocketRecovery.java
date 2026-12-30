package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.build.BuildSites;
import com.misterblusky9.pocket.build.CarriedBuilds;
import com.misterblusky9.pocket.compat.AccessorySlots;
import com.misterblusky9.pocket.legacy.LegacyHats;
import com.misterblusky9.pocket.pocket.PocketedSubLevelSavedData;
import com.misterblusky9.pocket.pocket.StoredSubLevelPacker;
import com.misterblusky9.pym.api.LostAndFound;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public final class PocketRecovery implements LostAndFound.Source {
    public static void register() {
        LostAndFound.register(new PocketRecovery());
        LostAndFound.carriedIn(AccessorySlots::forEach);
        LostAndFound.packer(new StoredSubLevelPacker());
    }

    @Override
    public String mod() {
        return PocketSized.MOD_ID;
    }

    @Override
    public void tokens(ItemStack stack, Consumer<UUID> out) {
        if (!(stack.getItem() instanceof PocketCaseItem)) return;
        UUID token = PocketCaseItem.token(stack);
        if (token != null) out.accept(token);
    }

    @Override
    public List<LostAndFound.Entry> lost(MinecraftServer server, Set<UUID> held) {
        List<LostAndFound.Entry> found = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(level);
            for (UUID token : storage.tokens()) {
                if (held.contains(token) || storage.wasDeployed(token) || CarriedBuilds.holds(token)) continue;
                CompoundTag saved = storage.peek(token);
                boolean legacy = LegacyHats.legacyPayload(saved);
                ItemStack item = legacy ? new ItemStack(Items.LEATHER_HELMET) : storage.carrier(token, level.registryAccess());
                boolean missing = legacy || item.isEmpty();
                if (!legacy && missing) item = PocketCaseItem.rebuild(level, token, saved);
                found.add(new LostAndFound.Entry(this, List.of(token), level, item, missing, storage.modified(token)));
            }
        }
        return found;
    }

    @Override
    public boolean stillLost(LostAndFound.Entry entry) {
        UUID token = entry.tokens().getFirst();
        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(entry.level());
        return storage.contains(token) && !storage.wasDeployed(token) && !CarriedBuilds.holds(token);
    }

    @Override
    public ItemStack take(LostAndFound.Entry entry) {
        UUID token = entry.tokens().getFirst();
        return LegacyHats.legacyPayload(PocketedSubLevelSavedData.getOrLoad(entry.level()).peek(token))
                ? LegacyHats.recover(entry.level(), token) : entry.item().copy();
    }

    @Override
    public @Nullable LostAndFound.Entry store(ServerLevel level, ItemStack stack) {
        if (!(stack.getItem() instanceof PocketCaseItem)) return null;
        UUID token = PocketCaseItem.token(stack);
        if (token == null || PocketCaseItem.payloadState(level, stack) != PocketCaseItem.PayloadState.AVAILABLE) return null;
        ServerLevel stored = BuildSites.storedIn(level, token);
        if (stored == null) return null;
        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(stored);
        storage.remember(token, stack, level.registryAccess());
        return new LostAndFound.Entry(this, List.of(token), stored, stack.copy(), false, storage.modified(token));
    }
}
