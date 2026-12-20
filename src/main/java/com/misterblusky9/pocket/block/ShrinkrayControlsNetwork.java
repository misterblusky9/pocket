package com.misterblusky9.pocket.block;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.UnaryOperator;

public final class ShrinkrayControlsNetwork {
    private static final int MAX_MEMBERS = 1024;
    private static final Map<Level, Map<BlockPos, Set<BlockPos>>> CONTROLS_BY_TARGET =
            Collections.synchronizedMap(new WeakHashMap<>());

    private ShrinkrayControlsNetwork() {}

    public record Members(Set<BlockPos> controls, Set<BlockPos> targets) {}

    static void register(Level level, BlockPos controls, Collection<BlockPos> targets) {
        if (level == null || targets.isEmpty()) return;
        Map<BlockPos, Set<BlockPos>> byTarget = CONTROLS_BY_TARGET.computeIfAbsent(level, l -> new HashMap<>());
        for (BlockPos target : targets) byTarget.computeIfAbsent(target, t -> new LinkedHashSet<>()).add(controls);
    }

    static void unregister(Level level, BlockPos controls, Collection<BlockPos> targets) {
        if (level == null || targets.isEmpty()) return;
        Map<BlockPos, Set<BlockPos>> byTarget = CONTROLS_BY_TARGET.get(level);
        if (byTarget == null) return;
        for (BlockPos target : targets) {
            Set<BlockPos> set = byTarget.get(target);
            if (set == null) continue;
            set.remove(controls);
            if (set.isEmpty()) byTarget.remove(target);
        }
    }

    public static Set<BlockPos> controlsOf(Level level, BlockPos target) {
        Map<BlockPos, Set<BlockPos>> byTarget = level == null ? null : CONTROLS_BY_TARGET.get(level);
        Set<BlockPos> set = byTarget == null ? null : byTarget.get(target);
        return set == null ? Set.of() : Set.copyOf(set);
    }

    public static Move beforeMove(Level level, Iterable<BlockPos> blocks) {
        Map<BlockPos, Set<BlockPos>> byTarget = CONTROLS_BY_TARGET.get(level);
        List<BlockPos> controls = new ArrayList<>();
        Map<BlockPos, Set<BlockPos>> targets = new HashMap<>();
        for (BlockPos pos : blocks) {
            if (byTarget != null) {
                Set<BlockPos> set = byTarget.get(pos);
                if (set != null && !set.isEmpty()) targets.put(pos.immutable(), Set.copyOf(set));
            }
            if (level.getBlockState(pos).getBlock() instanceof ShrinkrayControlsBlock) controls.add(pos.immutable());
        }
        return controls.isEmpty() && targets.isEmpty() ? null : new Move(controls, targets);
    }

    public record Move(List<BlockPos> controls, Map<BlockPos, Set<BlockPos>> targets) {
        public void after(ServerLevel level, SubLevelAssemblyHelper.AssemblyTransform transform) {
            UnaryOperator<BlockPos> map = pos -> this.targets.containsKey(pos) ? transform.apply(pos) : pos;
            Set<BlockPos> moved = new HashSet<>(this.controls);
            for (BlockPos pos : this.controls) {
                remap(transform.getLevel(), transform.apply(pos), map);
            }
            Set<BlockPos> seen = new HashSet<>();
            for (Set<BlockPos> set : this.targets.values()) {
                for (BlockPos pos : set) {
                    if (!moved.contains(pos) && seen.add(pos)) remap(level, pos, map);
                }
            }
        }

        private static void remap(Level level, BlockPos pos, UnaryOperator<BlockPos> map) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ShrinkrayControlsBlockEntity be) {
                be.remapLinks(map);
            }
        }
    }

    public static Members fromControls(Level level, BlockPos start) {
        Members members = new Members(new LinkedHashSet<>(), new LinkedHashSet<>());
        Deque<BlockPos> queue = new ArrayDeque<>();
        members.controls().add(start);
        queue.add(start);
        walk(level, members, queue);
        return members;
    }

    private static void walk(Level level, Members members, Deque<BlockPos> queue) {
        while (!queue.isEmpty() && members.controls().size() + members.targets().size() < MAX_MEMBERS) {
            BlockPos controls = queue.poll();
            if (!level.isLoaded(controls)
                    || !(level.getBlockEntity(controls) instanceof ShrinkrayControlsBlockEntity be)) continue;
            for (BlockPos target : be.links()) {
                if (!members.targets().add(target)) continue;
                for (BlockPos other : controlsOf(level, target)) {
                    if (members.controls().add(other)) queue.add(other);
                }
            }
        }
    }
}
