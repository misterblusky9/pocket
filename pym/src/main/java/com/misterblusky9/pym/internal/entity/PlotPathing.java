package com.misterblusky9.pym.internal.entity;

import com.misterblusky9.pym.api.ScaleBounds;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class PlotPathing {
    private PlotPathing() {
    }

    @Nullable
    public static SubLevel scaledFrame(Entity entity) {
        SubLevel subLevel = Sable.HELPER.getTrackingSubLevel(entity);
        if (subLevel == null) return null;
        return isUnit(scaleOf(subLevel)) ? null : subLevel;
    }

    public static double scale(Entity entity) {
        SubLevel subLevel = scaledFrame(entity);
        return subLevel == null ? ScaleBounds.FULL : scaleOf(subLevel);
    }

    public static double scaleOf(SubLevel subLevel) {
        double scale = Math.abs(subLevel.logicalPose().scale().x());
        return ScaleBounds.isValid(scale) ? scale : ScaleBounds.FULL;
    }

    public static boolean isUnit(double scale) {
        return ScaleBounds.same(scale, ScaleBounds.FULL);
    }
}
