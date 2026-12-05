package com.misterblusky9.pocket.client;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

public final class ScaleRefusalOutline {
    private static final String SLOT = "pocketScaleRefusal";
    private static final int COLOUR = 0xFF5D6C;
    private static final int TICKS = 40;

    public static void show(UUID subLevelId) {
        Level level = Minecraft.getInstance().level;
        if (level == null || subLevelId == null) return;
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return;
        SubLevel subLevel = container.getSubLevel(subLevelId);
        if (subLevel == null || subLevel.isRemoved()) return;
        BoundingBox3ic bounds = subLevel.getPlot().getBoundingBox();
        if (bounds == null) return;
        AABB box = new AABB(bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX() + 1, bounds.maxY() + 1, bounds.maxZ() + 1);
        Outliner.getInstance().showAABB(SLOT, box, TICKS).colored(COLOUR);
    }

    private ScaleRefusalOutline() {}
}
