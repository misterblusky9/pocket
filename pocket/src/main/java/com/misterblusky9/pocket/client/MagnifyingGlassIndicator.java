package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.compression.EntityCompressionTargeting;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public final class MagnifyingGlassIndicator {
    private static final int COLOUR = 0xFF5D6C;
    private static final int TICKS = 2;
    private static final IntSet TINY_ENTITIES = new IntOpenHashSet();

    public static void tick(ClientTickEvent.Post event) {
        TINY_ENTITIES.clear();
        if (!MagnifyingGlassZoom.isViewing()) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;

        double limit = MagnifyingGlassZoom.viewerScale(minecraft.player) / 16.0D;

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == minecraft.player || entity.isRemoved()) continue;
            double scale = EntityCompressionTargeting.scale(entity);
            if (Double.isFinite(scale) && scale > 0.0D && scale < limit) TINY_ENTITIES.add(entity.getId());
        }

        SubLevelContainer container = SubLevelContainer.getContainer(minecraft.level);
        if (container == null) return;

        for (SubLevel candidate : container.getAllSubLevels()) {
            if (!(candidate instanceof ClientSubLevel subLevel) || subLevel.isRemoved()) continue;

            double scale = subLevel.renderPose(1.0F).scale().x();
            if (!Double.isFinite(scale) || scale <= 0.0D || scale >= limit) continue;

            SubLevelOutlines.outline(subLevel, COLOUR, TICKS);
        }
    }

    public static boolean outlines(Entity entity) {
        return !TINY_ENTITIES.isEmpty() && TINY_ENTITIES.contains(entity.getId());
    }

    public static int colour() {
        return COLOUR;
    }

    private MagnifyingGlassIndicator() {}
}
