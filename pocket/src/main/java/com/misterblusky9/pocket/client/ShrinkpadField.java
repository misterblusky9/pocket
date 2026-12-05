package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.ShrinkpadBlock;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;

public final class ShrinkpadField {
    private static final Map<BlockEntity, Field> FIELDS = new WeakHashMap<>();
    private static volatile Glow glow = Glow.NONE;

    private record Field(Level level, Set<BlockPos> pads, boolean growing) {}

    private record Glow(@Nullable Level level, Map<BlockPos, Boolean> pads) {
        static final Glow NONE = new Glow(null, Map.of());
    }

    private ShrinkpadField() {}

    public static void tick(BlockEntity source, @Nullable Level level, @Nullable BlockPos fed, boolean growing) {
        if (level == null || fed == null || !ShrinkpadBlock.isPad(level.getBlockState(fed))) {
            if (FIELDS.remove(source) != null) refresh();
            return;
        }
        Field current = FIELDS.get(source);
        if (current != null && current.level == level && current.growing == growing
                && current.pads.contains(fed) && ShrinkpadBlock.intact(level, current.pads)) return;
        Set<BlockPos> floor = ShrinkpadBlock.floor(level, fed);
        if (floor == null) {
            if (FIELDS.remove(source) != null) refresh();
        } else {
            FIELDS.put(source, new Field(level, floor, growing));
            refresh();
        }
    }

    public static void removed(BlockEntity source) {
        if (FIELDS.remove(source) != null) refresh();
    }

    public static @Nullable Boolean growing(Level level, BlockPos pos) {
        for (Map.Entry<BlockEntity, Field> entry : FIELDS.entrySet()) {
            Field field = entry.getValue();
            if (field.level != level || entry.getKey().isRemoved()) continue;
            if (field.pads.contains(pos)) return field.growing;
        }
        return null;
    }

    public static boolean lit(Level level, BlockPos pos) {
        return growing(level, pos) != null;
    }

    public static @Nullable Boolean glow(BlockPos pos) {
        Glow current = glow;
        if (current.level == null || current.level != Minecraft.getInstance().level) return null;
        return current.pads.get(pos);
    }

    private static void refresh() {
        Level level = Minecraft.getInstance().level;
        Map<BlockPos, Boolean> pads = new HashMap<>();
        for (Map.Entry<BlockEntity, Field> entry : FIELDS.entrySet()) {
            Field field = entry.getValue();
            if (field.level != level || entry.getKey().isRemoved()) continue;
            for (BlockPos pad : field.pads) pads.put(pad, field.growing);
        }
        Glow previous = glow;
        Glow next = new Glow(level, Map.copyOf(pads));
        glow = next;
        if (level == null) return;

        Set<BlockPos> changed = new HashSet<>();
        if (previous.level == level) {
            previous.pads.forEach((pos, growing) -> {
                if (!Objects.equals(next.pads.get(pos), growing)) changed.add(pos);
            });
        }
        next.pads.forEach((pos, growing) -> {
            if (previous.level != level || !Objects.equals(previous.pads.get(pos), growing)) changed.add(pos);
        });
        Set<Long> sections = new HashSet<>();
        for (BlockPos pos : changed) {
            if (!sections.add(SectionPos.asLong(pos))) continue;
            remesh(level, pos);
        }
    }

    private static void remesh(Level level, BlockPos pos) {
        int x = SectionPos.blockToSectionCoord(pos.getX());
        int y = SectionPos.blockToSectionCoord(pos.getY());
        int z = SectionPos.blockToSectionCoord(pos.getZ());
        if (Sable.HELPER.getContaining(level, pos) instanceof ClientSubLevel mirror) {
            var renderData = mirror.getRenderData();
            if (renderData != null) renderData.setDirty(x, y, z, false);
            return;
        }
        Minecraft.getInstance().levelRenderer.setSectionDirty(x, y, z);
    }
}
