package com.misterblusky9.pocket.client;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public final class MagnifyingGlassIndicator {
    private static final String SLOT = "pocketLensTiny";
    private static final int COLOUR = 0xFF5D6C;
    private static final int TICKS = 2;

    public static void tick(ClientTickEvent.Post event) {
        if (!MagnifyingGlassZoom.isViewing()) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;

        SubLevelContainer container = SubLevelContainer.getContainer(minecraft.level);
        if (container == null) return;

        double limit = MagnifyingGlassZoom.viewerScale(minecraft.player) / 16.0D;
        for (SubLevel candidate : container.getAllSubLevels()) {
            if (!(candidate instanceof ClientSubLevel subLevel) || subLevel.isRemoved()) continue;

            double scale = subLevel.renderPose(1.0F).scale().x();
            if (!Double.isFinite(scale) || scale <= 0.0D || scale >= limit) continue;

            BoundingBox3ic bounds = subLevel.getPlot().getBoundingBox();
            if (bounds == null || bounds.minX() > bounds.maxX()
                    || bounds.minY() > bounds.maxY() || bounds.minZ() > bounds.maxZ()) continue;

            AABB box = new AABB(bounds.minX(), bounds.minY(), bounds.minZ(),
                    bounds.maxX() + 1, bounds.maxY() + 1, bounds.maxZ() + 1);
            Outliner.getInstance().showAABB(SLOT + subLevel.getUniqueId(), box, TICKS).colored(COLOUR);
        }
    }

    private MagnifyingGlassIndicator() {}
}
