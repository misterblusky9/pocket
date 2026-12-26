package com.misterblusky9.pocket.build;

import com.misterblusky9.pocket.block.FacadeAlignment;
import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pocket.network.BuildMirrorPayload;
import com.misterblusky9.pocket.pocket.PocketedSubLevelSavedData;
import com.misterblusky9.pym.api.Detached;
import com.misterblusky9.pym.api.PlotEntities;
import com.misterblusky9.pym.api.Plots;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelOccupancySavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class BuildSites {
    private static final double HELD_SCALE = 10.0 / (16.0 * 8.0);
    private static final String CHILDREN = "children";
    public static final String MIRROR_EPOCH = "epoch";
    private static final Map<UUID, Long> CLAIMED = new HashMap<>();
    private static final long CLAIM_GRACE_TICKS = 40L;

    public static int epoch(ServerLevel level, UUID token) {
        ServerLevel from = storedIn(level, token);
        return from == null ? 0 : PocketedSubLevelSavedData.getOrLoad(from).epoch(token);
    }

    public static boolean current(ServerLevel level, UUID token, ItemStack stack) {
        int held = CaseStamps.epoch(stack);
        int stored = epoch(level, token);
        if (held == stored) return true;
        Long claimed = CLAIMED.get(token);
        long age = claimed == null ? -1L : level.getGameTime() - claimed;
        return held == stored - 1 && age >= 0L && age < CLAIM_GRACE_TICKS;
    }

    public static boolean settle(ServerLevel level, UUID token, ItemStack stack) {
        if (!current(level, token, stack)) return false;
        int stored = epoch(level, token);
        if (CaseStamps.epoch(stack) != stored) CaseStamps.stampEpoch(stack, stored);
        return true;
    }

    public static int claim(ServerLevel level, UUID token) {
        ServerLevel from = storedIn(level, token);
        if (from == null) return 0;
        CLAIMED.put(token, level.getGameTime());
        return PocketedSubLevelSavedData.getOrLoad(from).claim(token);
    }

    public static @Nullable ServerSubLevel load(ServerLevel level, UUID token) {
        ServerLevel from = storedIn(level, token);
        if (from == null) return null;
        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(from);
        CompoundTag saved = storage.wasDeployed(token) ? null : storage.getCopy(token);
        if (saved == null || !saved.hasUUID("uuid")) return null;
        ServerSubLevel build = Detached.open(level, saved.getUUID("uuid"), saved.getCompound("plot"), from);
        FacadeAlignment.restore(build, saved);
        if (build != null && from != level) {
            storage.remove(token);
            PocketedSubLevelSavedData.getOrLoad(level).put(token, saved);
        }
        return build;
    }

    public static int[] reserveFreePlot(ServerLevel level) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        int[] slot = container == null ? null : Plots.free(container, -1, -1);
        if (slot == null) return null;
        container.getOccupancy().set(container.getIndex(slot[0], slot[1]));
        SubLevelOccupancySavedData.getOrLoad(level).setDirty();
        return slot;
    }

    public static void discardClone(ServerLevel level, UUID token) {
        ServerLevel from = storedIn(level, token);
        if (from == null || CarriedBuilds.holds(token)) return;
        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(from);
        CompoundTag saved = storage.peek(token);
        if (saved == null) return;
        PlotEntities.clear(from, saved.getCompound("plot"));
        release(from, saved.getCompound("plot"));
        for (Tag entry : saved.getList(CHILDREN, Tag.TAG_COMPOUND)) release(from, ((CompoundTag) entry).getCompound("plot"));
        storage.remove(token);
    }

    public static void release(ServerLevel level, CompoundTag plot) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        int x = plot.getInt("plot_x");
        int z = plot.getInt("plot_z");
        if (container == null || !Plots.inBounds(container, x, z) || container.getSubLevel(x, z) != null) return;
        container.getOccupancy().clear(container.getIndex(x, z));
        SubLevelOccupancySavedData.getOrLoad(level).setDirty();
    }

    public static void keepReserved(ServerLevel level, @Nullable CompoundTag held, @Nullable ServerLevel source,
                                    int sourceX, int sourceZ) {
        if (held != null && level == source && held.getInt("plot_x") == sourceX && held.getInt("plot_z") == sourceZ)
            return;
        if (held != null) release(level, held);
        if (source != null) reserve(source, sourceX, sourceZ);
    }

    private static void reserve(ServerLevel level, int x, int z) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null || !Plots.inBounds(container, x, z)) return;
        int index = container.getIndex(x, z);
        if (container.getOccupancy().get(index)) return;
        container.getOccupancy().set(index);
        SubLevelOccupancySavedData.getOrLoad(level).setDirty();
    }

    public static @Nullable ServerLevel storedIn(ServerLevel level, UUID token) {
        if (PocketedSubLevelSavedData.getOrLoad(level).contains(token)) return level;
        for (ServerLevel other : level.getServer().getAllLevels()) {
            if (PocketedSubLevelSavedData.getOrLoad(other).contains(token)) return other;
        }
        return null;
    }

    public static BuildMirrorPayload storedMirror(ServerLevel level, UUID token) {
        CompoundTag children = mirrorChildren(level, token);
        ServerLevel stored = storedIn(level, token);
        CompoundTag saved = stored == null ? null : PocketedSubLevelSavedData.getOrLoad(stored).getCopy(token);
        if (saved == null) return new BuildMirrorPayload(token, new CompoundTag(), children);
        CompoundTag plot = saved.getCompound("plot");
        if (stored == level) return new BuildMirrorPayload(token, plot, children);
        if (!Plots.view(saved.hasUUID("uuid") ? saved.getUUID("uuid") : token, plot, stored, level))
            return new BuildMirrorPayload(token, new CompoundTag(), children);
        for (Tag entry : children.getList(CHILDREN, Tag.TAG_COMPOUND)) {
            CompoundTag rider = (CompoundTag) entry;
            CompoundTag part = rider.getCompound("plot");
            if (!Plots.view(rider.getUUID("uuid"), part, stored, level)) continue;
            Pose3d relative = Detached.loadPose(rider.getCompound("relative"));
            Plots.localise(relative.position(), level, plot);
            Plots.localise(relative.rotationPoint(), level, part);
            rider.put("relative", Detached.savePose(relative));
        }
        return new BuildMirrorPayload(token, plot, children);
    }

    public static CompoundTag mirrorChildren(ServerLevel level, UUID token) {
        CompoundTag children = new CompoundTag();
        ServerLevel stored = storedIn(level, token);
        if (stored == null) return children;
        CompoundTag saved = PocketedSubLevelSavedData.getOrLoad(stored).peek(token);
        if (saved == null) return children;
        if (saved.hasUUID("uuid")) children.putUUID("uuid", saved.getUUID("uuid"));
        children.putInt(MIRROR_EPOCH, PocketedSubLevelSavedData.getOrLoad(stored).epoch(token));
        ListTag riders = saved.getList(CHILDREN, Tag.TAG_COMPOUND).copy();
        riders.addAll(PocketCaseItem.weldedRiders(saved));
        children.put(CHILDREN, riders);
        FacadeAlignment.stamp(children, saved.getCompound("user_data"));
        return children;
    }

    public static void watch(UUID token, ServerSubLevel build, ServerLevel level, BlockPos near) {
        Collection<UUID> tracking = build.getTrackingPlayers();
        Set<UUID> before = new HashSet<>(tracking);
        tracking.clear();
        BuildMirrorPayload payload = null;
        List<ServerPlayer> viewers = level.getChunkSource().chunkMap.getPlayers(new ChunkPos(near), false);
        boolean fresh = false;
        for (ServerPlayer viewer : viewers) {
            tracking.add(viewer.getUUID());
            if (before.contains(viewer.getUUID())) continue;
            fresh = true;
            if (payload == null) payload = CarriedBuilds.mirrorOf(token, build);
            PacketDistributor.sendToPlayer(viewer, payload);
        }
        if (fresh) for (ServerPlayer viewer : viewers) level.getChunkSource().chunkMap.move(viewer);
    }

    public static void hold(SubLevel build, Vector3dc position, Quaterniond orientation) {
        var pose = build.logicalPose();
        BlockPos centre = build.getPlot().getCenterBlock();
        pose.rotationPoint().set(new Vector3d(centre.getX(), centre.getY(), centre.getZ()));
        pose.position().set(position);
        pose.orientation().set(orientation);
        pose.scale().set(HELD_SCALE);
    }

    public static BlockPos scaffoldOrigin(SubLevel child, int size, int[] offset) {
        return child.getPlot().getCenterBlock().offset(-size / 2 - offset[0], -size / 2 - offset[1], -size / 2 - offset[2]);
    }

    private BuildSites() {}
}
