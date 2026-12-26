package com.misterblusky9.pocket.compat;

import com.misterblusky9.pocket.block.FacadeAlignment;
import com.misterblusky9.pocket.block.HelmBearingBlockEntity;
import com.misterblusky9.pocket.compat.simulated.CrossScaleWeldSync;
import com.misterblusky9.pocket.compat.simulated.JointGroups;
import com.misterblusky9.pocket.compat.simulated.WeldRecord;
import com.misterblusky9.pocket.compat.simulated.WeldRuntime;
import com.misterblusky9.pocket.compat.simulated.WeldStore;
import com.misterblusky9.pocket.compat.simulated.WeldTransfer;
import com.misterblusky9.pocket.item.CaseSeal;
import com.misterblusky9.pocket.item.ModDataComponents;
import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pocket.legacy.LegacyHats;
import com.misterblusky9.pym.api.Detached;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniondc;
import org.joml.Vector3dc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

public final class Hats {
    public interface Stand {
        BlockPos pos();

        ItemStack activator();

        void edit(UnaryOperator<ItemStack> change);

        @Nullable UUID hat();

        int size();

        int[] offset();
    }

    public interface Bridge {
        boolean isHat(@Nullable SubLevel subLevel);

        boolean onStand(@Nullable SubLevel subLevel);

        boolean isDummy(BlockState state);

        default boolean takesGlue(Level level, BlockPos pos) { return false; }

        default void wake(ServerLevel level, BlockPos pos) {}

        @Nullable ServerSubLevel standBuild(ServerSubLevel found);

        @Nullable ServerSubLevel release(ServerSubLevel standBuild, Player player, Predicate<ServerSubLevel> ready);

        @Nullable ServerSubLevel unfold(ServerSubLevel part);

        boolean locked(Level level, BlockPos pos, Player player);

        @Nullable Stand standBase(Level level, BlockHitResult hit);

        @Nullable Stand standAt(Level level, BlockPos pos);

        boolean locks(Stand stand, Player player);

        @Nullable ServerSubLevel liveHat(@Nullable UUID token);

        @Nullable SubLevel mirror(@Nullable UUID token);

        @Nullable UUID token(ItemStack stack);

        ItemStack plain(ItemStack stack);

        @Nullable ItemStack duplicate(ServerLevel level, ItemStack stack);

        void discardClone(ServerLevel level, UUID token);

        boolean mount(ServerSubLevel target, Set<UUID> riders, UUID small, Quaterniondc orientation,
                      Vector3dc smallAnchor, Vector3dc targetAnchor);
    }

    private static final Bridge NONE = new Bridge() {
        @Override public boolean isHat(@Nullable SubLevel subLevel) { return false; }
        @Override public boolean onStand(@Nullable SubLevel subLevel) { return false; }
        @Override public boolean isDummy(BlockState state) { return false; }
        @Override public @Nullable ServerSubLevel standBuild(ServerSubLevel found) { return null; }
        @Override public @Nullable ServerSubLevel release(ServerSubLevel standBuild, Player player,
                                                         Predicate<ServerSubLevel> ready) { return null; }
        @Override public @Nullable ServerSubLevel unfold(ServerSubLevel part) { return part; }
        @Override public boolean locked(Level level, BlockPos pos, Player player) { return false; }
        @Override public @Nullable Stand standBase(Level level, BlockHitResult hit) { return null; }
        @Override public @Nullable Stand standAt(Level level, BlockPos pos) { return null; }
        @Override public boolean locks(Stand stand, Player player) { return false; }
        @Override public @Nullable ServerSubLevel liveHat(@Nullable UUID token) { return null; }
        @Override public @Nullable SubLevel mirror(@Nullable UUID token) { return null; }
        @Override public @Nullable UUID token(ItemStack stack) { return null; }
        @Override public ItemStack plain(ItemStack stack) { return stack; }
        @Override public @Nullable ItemStack duplicate(ServerLevel level, ItemStack stack) { return null; }
        @Override public void discardClone(ServerLevel level, UUID token) {}
        @Override public boolean mount(ServerSubLevel target, Set<UUID> riders, UUID small, Quaterniondc orientation,
                                       Vector3dc smallAnchor, Vector3dc targetAnchor) { return false; }
    };

    private static Bridge bridge = NONE;

    public static void install(Bridge installed) {
        bridge = installed;
    }

    public static Bridge get() {
        return bridge;
    }

    public static boolean installed() {
        return bridge != NONE;
    }

    public static boolean sealLocks(ItemStack hat, Player player) {
        CaseSeal seal = hat.get(ModDataComponents.SEAL.get());
        return seal != null && !seal.canCut(player);
    }

    public static boolean sealed(ItemStack hat) {
        return hat.has(ModDataComponents.SEAL.get());
    }

    public static void stripSeal(ItemStack hat) {
        if (!LegacyHats.isLegacyHat(hat)) hat.remove(ModDataComponents.SEAL.get());
    }

    public static boolean holdsGlue(ServerLevel level, BlockPos pos) {
        for (WeldRecord record : WeldStore.get(level).all())
            if (record.smallPos().equals(pos) || record.bigPos().equals(pos)) return true;
        return false;
    }

    public static boolean pruneWelds(ServerLevel level, ServerSubLevel hat) {
        List<ServerSubLevel> children = Detached.children(hat);
        WeldStore store = WeldStore.get(level);
        boolean changed = false;
        Set<UUID> members = new HashSet<>();
        members.add(hat.getUniqueId());
        for (ServerSubLevel child : children) {
            members.add(child.getUniqueId());
            for (WeldRecord record : store.touching(child.getUniqueId())) {
                if (!WeldRuntime.glueLost(level, record)) continue;
                store.remove(record.weldId());
                changed = true;
            }
        }
        Set<UUID> reached = new HashSet<>();
        ArrayDeque<UUID> queue = new ArrayDeque<>();
        reached.add(hat.getUniqueId());
        queue.add(hat.getUniqueId());
        while (!queue.isEmpty()) {
            UUID id = queue.removeFirst();
            for (WeldRecord record : store.touching(id)) {
                UUID other = record.other(id);
                if (other != null && members.contains(other) && reached.add(other)) queue.add(other);
            }
        }
        if (reached.size() < members.size()) reachJoints(hat, children, members, reached);
        for (ServerSubLevel child : children) {
            if (reached.contains(child.getUniqueId())) continue;
            Detached.release(child);
            changed = true;
        }
        if (changed) CrossScaleWeldSync.broadcast(level);
        return changed;
    }

    public static @Nullable BlockPos gluedAt(ServerSubLevel part) {
        ServerSubLevel hat = Detached.parent(part);
        if (hat == null) return null;
        while (Detached.parent(hat) != null) hat = Detached.parent(hat);
        UUID id = part.getUniqueId();
        List<WeldRecord> glue = WeldStore.get(part.getLevel()).touching(id);
        if (glue.isEmpty()) return null;
        List<ServerSubLevel> others = new ArrayList<>(Detached.children(hat));
        others.remove(part);
        Set<UUID> members = new HashSet<>();
        members.add(hat.getUniqueId());
        for (ServerSubLevel other : others) members.add(other.getUniqueId());
        Set<UUID> reached = new HashSet<>();
        reached.add(hat.getUniqueId());
        reachJoints(hat, others, members, reached);
        BlockPos held = null;
        for (WeldRecord record : glue) {
            UUID other = record.other(id);
            if (other == null || !reached.contains(other)) continue;
            BlockPos at = record.posFor(id.equals(record.smallSubLevel()));
            if (other.equals(hat.getUniqueId())) return at;
            if (held == null) held = at;
        }
        return held;
    }

    private static void reachJoints(ServerSubLevel hat, List<ServerSubLevel> children, Set<UUID> members,
                                    Set<UUID> reached) {
        Map<UUID, Set<UUID>> joints = new HashMap<>();
        List<ServerSubLevel> parts = new ArrayList<>(children);
        parts.add(hat);
        for (ServerSubLevel part : parts) {
            UUID id = part.getUniqueId();
            for (UUID other : JointGroups.named(part, members)) {
                joints.computeIfAbsent(id, ignored -> new HashSet<>()).add(other);
                joints.computeIfAbsent(other, ignored -> new HashSet<>()).add(id);
            }
            for (WeldRecord record : WeldStore.get(hat.getLevel()).touching(id)) {
                UUID other = record.other(id);
                if (other != null && members.contains(other)) joints.computeIfAbsent(id, ignored -> new HashSet<>()).add(other);
            }
        }
        ArrayDeque<UUID> queue = new ArrayDeque<>(reached);
        while (!queue.isEmpty()) {
            for (UUID other : joints.getOrDefault(queue.removeFirst(), Set.of()))
                if (reached.add(other)) queue.add(other);
        }
    }

    public static void storeWelds(CompoundTag saved, ServerSubLevel hat) {
        WeldTransfer.storeBuild(saved, hat);
    }

    public static void restoreWelds(ServerLevel level, CompoundTag saved, Map<UUID, ServerSubLevel> parts) {
        WeldTransfer.restoreBuild(level, saved, parts);
    }

    public static void forgetWelds(ServerSubLevel hat) {
        WeldTransfer.forgetBuild(hat);
    }

    public static void storeAlignment(CompoundTag saved, ServerSubLevel hat) {
        FacadeAlignment.store(saved, hat);
    }

    public static void restoreAlignment(@Nullable ServerSubLevel hat, CompoundTag saved) {
        FacadeAlignment.restore(hat, saved);
    }

    public static void stampAlignment(CompoundTag mirror, @Nullable CompoundTag userData) {
        FacadeAlignment.stamp(mirror, userData);
    }

    public static void carryAlignment(ServerSubLevel before, ServerSubLevel after) {
        FacadeAlignment.carry(before, after);
    }

    public static void disassembleHelms(ServerSubLevel build) {
        if (build.isRemoved() || build.getPlot() == null) return;
        List<HelmBearingBlockEntity> helms = new ArrayList<>();
        for (PlotChunkHolder holder : build.getPlot().getLoadedChunks())
            for (BlockEntity entity : holder.getChunk().getBlockEntities().values())
                if (entity instanceof HelmBearingBlockEntity helm && !helm.isRemoved()) helms.add(helm);
        for (HelmBearingBlockEntity helm : helms) helm.disassemble();
    }

    public static void anchorReleased(ServerSubLevel released, int[] anchor) {
        PocketCaseItem.hatAnchor(released, anchor);
    }

    public static boolean isLegacyHat(ItemStack stack) {
        return LegacyHats.isLegacyHat(stack);
    }

    public static @Nullable ItemStack convertLegacy(ServerLevel level, ItemStack hat, Consumer<ItemStack> give) {
        return LegacyHats.convert(level, hat, give);
    }

    public static boolean isHat(@Nullable SubLevel subLevel) {
        return bridge.isHat(subLevel);
    }

    public static boolean hatItem(ItemStack stack) {
        return bridge.token(stack) != null;
    }

    public static boolean isHatPlot(SubLevel subLevel) {
        return bridge.isDummy(subLevel.getLevel().getBlockState(subLevel.getPlot().getCenterBlock()));
    }

    private Hats() {}
}
