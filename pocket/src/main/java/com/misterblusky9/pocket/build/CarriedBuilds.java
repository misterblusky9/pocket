package com.misterblusky9.pocket.build;

import com.misterblusky9.pocket.block.FacadeAlignment;
import com.misterblusky9.pocket.config.DeviceRanges;
import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pocket.item.PocketContainer;
import com.misterblusky9.pocket.network.BuildMirrorPayload;
import com.misterblusky9.pocket.pocket.PocketedSubLevelSavedData;
import com.misterblusky9.pym.api.Detached;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;

public final class CarriedBuilds {
    private static final int HOTBAR = 9;

    private static final class Live {
        final ServerSubLevel build;
        int kept;
        ItemStack stack = ItemStack.EMPTY;

        Live(ServerSubLevel build) {
            this.build = build;
        }
    }

    private static final Map<UUID, Live> LIVE = new HashMap<>();
    private static final Map<AbstractContainerMenu, Boolean> LISTENED = new WeakHashMap<>();
    private static int now;

    public static void keep(ServerLevel level, UUID token, BlockPos near, ItemStack stack, Consumer<ServerSubLevel> pose,
                            Runnable stamped) {
        if (PocketContainer.of(stack) == PocketContainer.CREATIVE_POCKET_CASE) return;
        if (!BuildSites.settle(level, token, stack)) return;
        Live live = LIVE.get(token);
        if (live != null && (live.build.isRemoved() || live.build.getLevel() != level)) {
            close(token);
            live = null;
        }
        if (live != null && live.kept == now && live.stack != stack) return;
        if (live == null) {
            ServerSubLevel opened = BuildSites.load(level, token);
            if (opened == null) return;
            CaseStamps.stampEpoch(stack, BuildSites.claim(level, token));
            stamped.run();
            live = new Live(opened);
            LIVE.put(token, live);
        }
        live.kept = now;
        live.stack = stack;
        pose.accept(live.build);
        BuildSites.watch(token, live.build, level, near);
    }

    public static boolean holds(UUID token) {
        Live live = LIVE.get(token);
        return live != null && !live.build.isRemoved();
    }

    public static void flush(UUID token) {
        Live live = LIVE.get(token);
        if (live != null && !live.build.isRemoved()) save(token, live.build, live.stack);
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean held = DeviceRanges.liveCasesHeld();
        boolean armor = DeviceRanges.liveCasesArmor();
        boolean hotbar = DeviceRanges.liveCasesHotbar();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.isArmor() ? armor : held) carry(player, player.getItemBySlot(slot));
        }
        int selected = player.getInventory().selected;
        for (int i = 0; i < HOTBAR; i++) {
            if (i == selected ? held : hotbar) carry(player, player.getInventory().getItem(i));
        }
        if (LISTENED.putIfAbsent(player.inventoryMenu, Boolean.TRUE) == null) listen(player);
    }

    private static void listen(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) arrived(player, stack);
        player.inventoryMenu.addSlotListener(new ContainerListener() {
            @Override
            public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {
                arrived(player, stack);
            }

            @Override
            public void dataChanged(AbstractContainerMenu menu, int index, int value) {}
        });
    }

    private static void arrived(ServerPlayer player, ItemStack stack) {
        UUID token = stack.getItem() instanceof PocketCaseItem ? PocketCaseItem.token(stack) : null;
        if (token != null) BuildSites.settle(player.serverLevel(), token, stack);
    }

    private static void carry(ServerPlayer player, ItemStack stack) {
        UUID token = stack.getItem() instanceof PocketCaseItem ? PocketCaseItem.token(stack) : null;
        if (token == null) return;
        keep(player.serverLevel(), token, player.blockPosition(), stack, build -> BuildSites.hold(build,
                new Vector3d(player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ()),
                new Quaterniond().rotateY(Math.toRadians(180.0 - player.getYRot()))),
                () -> player.containerMenu.broadcastChanges());
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        for (Map.Entry<UUID, Live> entry : List.copyOf(LIVE.entrySet())) {
            if (entry.getValue().kept != now) close(entry.getKey());
        }
        now++;
    }

    public static void close(UUID token) {
        Live live = LIVE.remove(token);
        if (live == null) return;
        save(token, live.build, live.stack);
        Detached.close(live.build);
    }

    private static void save(UUID token, ServerSubLevel build, ItemStack stack) {
        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(build.getLevel());
        if (!storage.contains(token)) return;
        storage.edit(token, saved -> {
            if (changed(build)) {
                saved.put("plot", build.getPlot().save());
                PocketCaseItem.refreshIntegrity(saved, build);
            }
            FacadeAlignment.store(saved, build);
        });
        if (token.equals(PocketCaseItem.token(stack))) storage.remember(token, stack, build.getLevel().registryAccess());
    }

    private static boolean changed(ServerSubLevel build) {
        for (var holder : build.getPlot().getLoadedChunks())
            if (holder.getChunk().isUnsaved()) return true;
        return false;
    }

    public static @Nullable BuildMirrorPayload mirror(UUID token, ServerPlayer viewer) {
        Live live = LIVE.get(token);
        if (live == null || live.build.getLevel() != viewer.serverLevel()) return null;
        live.build.getTrackingPlayers().add(viewer.getUUID());
        return mirrorOf(token, live.build);
    }

    static BuildMirrorPayload mirrorOf(UUID token, ServerSubLevel build) {
        CompoundTag children = BuildSites.mirrorChildren(build.getLevel(), token);
        FacadeAlignment.stamp(children, build.getUserDataTag());
        return new BuildMirrorPayload(token, Detached.mirrorPlot(build), children);
    }

    public static void onLevelSave(LevelEvent.Save event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        for (Map.Entry<UUID, Live> entry : LIVE.entrySet()) {
            if (entry.getValue().build.getLevel() == level) save(entry.getKey(), entry.getValue().build, entry.getValue().stack);
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        for (UUID token : List.copyOf(LIVE.keySet())) close(token);
    }

    private CarriedBuilds() {}
}
