package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.FacadeAlignment;
import com.misterblusky9.pocket.build.BuildSites;
import com.misterblusky9.pocket.build.CaseStamps;
import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pocket.network.BuildMirrorPayload;
import com.misterblusky9.pocket.network.BuildMirrorRequestPayload;
import com.misterblusky9.pym.api.Detached;
import com.misterblusky9.pym.api.client.Mirrors;
import com.misterblusky9.pym.api.client.Portrait;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class BuildMirrors {
    private static final int IDLE_TICKS = 100;
    private static final int RETRY_TICKS = 100;
    private static final int BUSY_RETRY_TICKS = 5;
    private static final int SETTLE_TICKS = 20;
    private static final Map<UUID, ClientSubLevel> MIRRORS = new HashMap<>();
    private static final Map<UUID, BuildMirrorPayload> CONTENT = new HashMap<>();
    private static final Map<UUID, Long> USED = new HashMap<>();
    private static final Map<UUID, Long> REQUESTED = new HashMap<>();
    private static final Map<UUID, Integer> ASKED_EPOCH = new HashMap<>();
    private static final Set<UUID> MISSING = new HashSet<>();
    private static final Map<UUID, List<Rider>> RIDERS = new HashMap<>();
    private static final Map<UUID, Integer> EPOCHS = new HashMap<>();
    private static final Map<UUID, Long> ACCEPTED = new HashMap<>();

    public record Rider(ClientSubLevel mirror, Pose3d relative) {
        public Pose3d at() {
            return relative;
        }
    }

    public static @Nullable ClientSubLevel get(ItemStack stack) {
        UUID token = PocketCaseItem.token(stack);
        return token != null && current(token, stack) ? get(token) : null;
    }

    public static @Nullable ClientSubLevel preview(ItemStack stack) {
        UUID token = PocketCaseItem.token(stack);
        if (token == null) return null;
        boolean upToDate = current(token, stack);
        int held = CaseStamps.epoch(stack);
        int shown = EPOCHS.getOrDefault(token, 0);
        return upToDate || (held > shown && MIRRORS.containsKey(token)) ? get(token) : null;
    }

    public static boolean current(UUID token, ItemStack stack) {
        int held = CaseStamps.epoch(stack);
        int shown = EPOCHS.getOrDefault(token, 0);
        ClientLevel level = Minecraft.getInstance().level;
        if (held > shown && level != null) requestEpoch(token, held, level.getGameTime());
        return held == shown;
    }

    private static void requestEpoch(UUID token, int epoch, long now) {
        if (ASKED_EPOCH.getOrDefault(token, -1) >= epoch) {
            request(token, now);
            return;
        }
        ASKED_EPOCH.put(token, epoch);
        REQUESTED.put(token, now);
        PacketDistributor.sendToServer(new BuildMirrorRequestPayload(token));
    }

    public static @Nullable ClientSubLevel get(@Nullable UUID token) {
        ClientLevel level = Minecraft.getInstance().level;
        if (token == null || level == null) return null;
        ClientSubLevel mirror = MIRRORS.get(token);
        if (mirror == null) {
            request(token, level.getGameTime());
            return null;
        }
        if (!Portrait.canDraw(mirror)) return null;
        USED.put(token, level.getGameTime());
        return mirror;
    }

    public static @Nullable ClientSubLevel peek(@Nullable UUID token) {
        ClientLevel level = Minecraft.getInstance().level;
        if (token == null || level == null) return null;
        ClientSubLevel mirror = MIRRORS.get(token);
        if (mirror == null) request(token, level.getGameTime());
        else USED.put(token, level.getGameTime());
        return mirror;
    }

    public static @Nullable ClientSubLevel interim(ItemStack stack) {
        UUID token = PocketCaseItem.token(stack);
        if (token == null) return null;
        int held = CaseStamps.epoch(stack);
        int shown = EPOCHS.getOrDefault(token, 0);
        if (held == shown || held < shown && !settling(token)) return null;
        return get(token);
    }

    public static boolean pending(ItemStack stack) {
        UUID token = PocketCaseItem.token(stack);
        return token != null && !MISSING.contains(token)
                && (CaseStamps.epoch(stack) >= EPOCHS.getOrDefault(token, 0) || settling(token));
    }

    private static boolean settling(UUID token) {
        Long at = ACCEPTED.get(token);
        ClientLevel level = Minecraft.getInstance().level;
        return at != null && level != null && level.getGameTime() - at < SETTLE_TICKS;
    }

    public static List<Rider> riders(UUID token) {
        return RIDERS.getOrDefault(token, List.of());
    }

    public static Collection<ClientSubLevel> open() {
        return MIRRORS.values();
    }

    private static boolean containsPart(UUID token, ClientSubLevel root, SubLevel candidate) {
        if (root == candidate) return true;
        for (Rider rider : riders(token)) if (rider.mirror() == candidate) return true;
        return false;
    }

    private static void request(UUID token, long now) {
        Long asked = REQUESTED.get(token);
        if (asked != null && now - asked < RETRY_TICKS) return;
        REQUESTED.put(token, now);
        PacketDistributor.sendToServer(new BuildMirrorRequestPayload(token));
    }

    public static void accept(BuildMirrorPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        UUID token = payload.token();
        int incomingEpoch = payload.children().getInt(BuildSites.MIRROR_EPOCH);
        if (incomingEpoch < EPOCHS.getOrDefault(token, 0)) return;
        if (payload.plot().isEmpty()) {
            MISSING.add(token);
            return;
        }
        if (payload.children().contains(FacadeAlignment.MIRROR_KEY, Tag.TAG_INT_ARRAY))
            CopycatFacadeFrames.acceptAlignment(
                    payload.children().hasUUID("uuid") ? payload.children().getUUID("uuid") : token,
                    payload.children().getIntArray(FacadeAlignment.MIRROR_KEY));
        ClientSubLevel existing = MIRRORS.get(token);
        BuildMirrorPayload previous = CONTENT.get(token);
        List<Rider> existingRiders = RIDERS.getOrDefault(token, List.of());
        boolean ridersComplete = existingRiders.size() == payload.children()
                .getList("children", Tag.TAG_COMPOUND).size()
                && existingRiders.stream().noneMatch(rider -> rider.mirror().isRemoved());
        if (existing != null && !existing.isRemoved() && existing.getLevel() == level
                && ridersComplete && previous != null && sameContent(previous, payload)) {
            EPOCHS.put(token, incomingEpoch);
            USED.put(token, level.getGameTime());
            ACCEPTED.put(token, level.getGameTime());
            MISSING.remove(token);
            REQUESTED.remove(token);
            ASKED_EPOCH.remove(token);
            return;
        }
        ClientSubLevel old = MIRRORS.remove(token);
        if (old != null) {
            Mirrors.close(old);
            forget(token);
        }
        dismount(token);
        UUID id = payload.children().hasUUID("uuid") ? payload.children().getUUID("uuid") : token;
        ClientSubLevel mirror = Mirrors.open(level, id, payload.plot());
        if (mirror == null && evict(level, payload.plot())) mirror = Mirrors.open(level, id, payload.plot());
        if (mirror == null) {
            MISSING.add(token);
            if (occupied(level, payload.plot()))
                REQUESTED.put(token, level.getGameTime() - RETRY_TICKS + BUSY_RETRY_TICKS);
            return;
        }
        MISSING.remove(token);
        MIRRORS.put(token, mirror);
        CONTENT.put(token, payload);
        EPOCHS.put(token, incomingEpoch);
        ACCEPTED.put(token, level.getGameTime());
        REQUESTED.remove(token);
        ASKED_EPOCH.remove(token);
        List<Rider> riders = new ArrayList<>();
        for (Tag entry : payload.children().getList("children", Tag.TAG_COMPOUND)) {
            CompoundTag rider = (CompoundTag) entry;
            ClientSubLevel child = Mirrors.open(level, rider.getUUID("uuid"), rider.getCompound("plot"));
            if (child == null && evict(level, rider.getCompound("plot")))
                child = Mirrors.open(level, rider.getUUID("uuid"), rider.getCompound("plot"));
            if (child != null) riders.add(new Rider(child, Detached.loadPose(rider.getCompound("relative"))));
        }
        if (!riders.isEmpty()) RIDERS.put(token, riders);
        USED.put(token, level.getGameTime());
    }

    private static boolean sameContent(BuildMirrorPayload previous, BuildMirrorPayload incoming) {
        if (!previous.plot().equals(incoming.plot())) return false;
        CompoundTag before = previous.children();
        CompoundTag after = incoming.children();
        if (before.size() != after.size()) return false;
        for (String key : before.getAllKeys()) {
            if (key.equals(BuildSites.MIRROR_EPOCH)) continue;
            if (!java.util.Objects.equals(before.get(key), after.get(key))) return false;
        }
        return true;
    }

    private static boolean evict(ClientLevel level, CompoundTag plot) {
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return false;
        int x = plot.getInt("plot_x");
        int z = plot.getInt("plot_z");
        int side = 1 << container.getLogSideLength();
        if (x < 0 || z < 0 || x >= side || z >= side) return false;
        SubLevel there = container.getSubLevel(x, z);
        if (there == null) return false;
        for (Map.Entry<UUID, ClientSubLevel> entry : MIRRORS.entrySet()) {
            UUID token = entry.getKey();
            if (!containsPart(token, entry.getValue(), there)) continue;
            Mirrors.close(entry.getValue());
            MIRRORS.remove(token);
            EPOCHS.remove(token);
            forget(token);
            dismount(token);
            return container.getSubLevel(x, z) == null;
        }
        return false;
    }

    private static boolean occupied(ClientLevel level, CompoundTag plot) {
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        int x = plot.getInt("plot_x");
        int z = plot.getInt("plot_z");
        int side = container == null ? 0 : 1 << container.getLogSideLength();
        return x >= 0 && z >= 0 && x < side && z < side && container.getSubLevel(x, z) != null;
    }

    public static void tick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Minecraft.getInstance().isPaused() || !level.tickRateManager().runsNormally()) return;
        long now = level.getGameTime();
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            for (ItemStack stack : player.getInventory().items) keep(stack, now);
            for (ItemStack stack : player.getInventory().armor) keep(stack, now);
            for (ItemStack stack : player.getInventory().offhand) keep(stack, now);
        }
        Iterator<Map.Entry<UUID, ClientSubLevel>> iterator = MIRRORS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ClientSubLevel> entry = iterator.next();
            UUID token = entry.getKey();
            ClientSubLevel mirror = entry.getValue();
            if (mirror.isRemoved()) {
                iterator.remove();
                EPOCHS.remove(token);
                forget(token);
                dismount(token);
            } else if (now - USED.getOrDefault(token, now) > IDLE_TICKS) {
                Mirrors.close(mirror);
                iterator.remove();
                EPOCHS.remove(token);
                forget(token);
                dismount(token);
            }
        }
    }

    private static void dismount(UUID token) {
        List<Rider> riders = RIDERS.remove(token);
        if (riders != null) riders.forEach(rider -> Mirrors.close(rider.mirror()));
    }

    private static void forget(UUID token) {
        CONTENT.remove(token);
        ACCEPTED.remove(token);
        USED.remove(token);
        REQUESTED.remove(token);
    }

    private static void keep(ItemStack stack, long now) {
        UUID token = PocketCaseItem.token(stack);
        if (token == null) return;
        if (!MIRRORS.containsKey(token)) request(token, now);
        else if (current(token, stack)) USED.put(token, now);
    }

    public static void clear(LevelEvent.Unload event) {
        if (!event.getLevel().isClientSide()) return;
        MIRRORS.clear();
        CONTENT.clear();
        EPOCHS.clear();
        ACCEPTED.clear();
        USED.clear();
        REQUESTED.clear();
        ASKED_EPOCH.clear();
        MISSING.clear();
        RIDERS.clear();
    }

    private BuildMirrors() {}
}
