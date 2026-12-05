package com.misterblusky9.pocket.client;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class CompressionConduitPath {
    static final int GUIDE_SEGMENTS = 64;
    private static final int MAX_RENDER_SEGMENTS = 256;
    private static final double EPSILON = 1.0E-7D;

    private Vec3[] previous;
    private Vec3[] current;
    private double previousReach;
    private double reach;

    boolean initialized() {
        return this.current != null;
    }

    double reach() {
        return this.reach;
    }

    double length() {
        return this.current == null ? 0.0D : length(this.current);
    }

    void update(Vec3[] guide, double speed) {
        this.previous = this.current == null ? guide : this.current;
        this.current = guide;
        this.previousReach = this.reach;
        this.reach = Math.min(length(guide), this.reach + speed);
    }

    void freeze() {
        this.previous = this.current;
        this.previousReach = this.reach;
    }

    boolean reached() {
        return this.current != null && this.reach >= length(this.current) - EPSILON;
    }

    Vec3 tip() {
        if (this.current == null) return Vec3.ZERO;
        return sample(this.current, cumulative(this.current), this.reach);
    }

    List<Vec3> frame(float partialTick, Vec3 muzzle, Vec3 attachedTip, double spacing) {
        if (this.current == null) return List.of();
        float partial = Mth.clamp(partialTick, 0.0F, 1.0F);
        Vec3[] points = new Vec3[this.current.length];
        Vec3 first = this.previous[0].lerp(this.current[0], partial);
        Vec3 last = this.previous[this.current.length - 1].lerp(this.current[this.current.length - 1], partial);
        Vec3 muzzleDelta = muzzle.subtract(first);
        Vec3 tipDelta = attachedTip == null ? Vec3.ZERO : attachedTip.subtract(last);
        for (int i = 0; i < points.length; i++) {
            double t = i / (double) GUIDE_SEGMENTS;
            points[i] = this.previous[i].lerp(this.current[i], partial)
                    .add(muzzleDelta.scale(Math.pow(1.0D - t, 3.0D)))
                    .add(tipDelta.scale(Math.pow(t, 3.0D)));
        }
        double[] arc = cumulative(points);
        double total = arc[arc.length - 1];
        boolean full = this.previousReach >= length(this.previous) - EPSILON
                && this.reach >= length(this.current) - EPSILON;
        double visible = full ? total : Math.min(total, Mth.lerp(partial, this.previousReach, this.reach));
        return resample(points, arc, visible, spacing);
    }

    private static List<Vec3> resample(Vec3[] points, double[] arc, double visible, double spacing) {
        if (visible <= EPSILON) return List.of();
        int segments = Mth.clamp((int) Math.ceil(visible / Math.max(spacing, EPSILON)), 1, MAX_RENDER_SEGMENTS);
        List<Vec3> result = new ArrayList<>(segments + 1);
        for (int i = 0; i <= segments; i++) result.add(sample(points, arc, visible * i / segments));
        return result;
    }

    private static double[] cumulative(Vec3[] points) {
        double[] arc = new double[points.length];
        for (int i = 1; i < points.length; i++) arc[i] = arc[i - 1] + points[i - 1].distanceTo(points[i]);
        return arc;
    }

    static double length(Vec3[] points) {
        double length = 0.0D;
        for (int i = 1; i < points.length; i++) length += points[i - 1].distanceTo(points[i]);
        return length;
    }

    private static Vec3 sample(Vec3[] points, double[] arc, double distance) {
        if (distance <= 0.0D) return points[0];
        for (int i = 1; i < points.length; i++) {
            if (distance <= arc[i]) {
                double width = arc[i] - arc[i - 1];
                return width <= EPSILON ? points[i] : points[i - 1].lerp(points[i], (distance - arc[i - 1]) / width);
            }
        }
        return points[points.length - 1];
    }
}
