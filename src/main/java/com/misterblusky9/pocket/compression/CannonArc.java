package com.misterblusky9.pocket.compression;

import com.misterblusky9.pocket.config.DeviceRanges;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class CannonArc {
    private static final int SEGMENTS = 32;
    private static final int MAX_SEGMENTS = 256;

    private CannonArc() {}

    public static double localGravity() {
        double range = DeviceRanges.mountedCannonRange();
        double drop = DeviceRanges.mountedCannonDrop();
        return range > 0.0D && drop > 0.0D ? drop / (range * range) : 0.0D;
    }

    public static double worldGravity(double scale) {
        return scale > 0.0D && Double.isFinite(scale) ? localGravity() / scale : 0.0D;
    }

    public static Vec3 at(Vec3 start, Vec3 direction, double gravity, double t) {
        return start.add(direction.scale(t)).add(0.0D, -gravity * t * t, 0.0D);
    }

    public static double time(Vec3 start, Vec3 direction, Vec3 point) {
        Vec3 offset = point.subtract(start);
        double flat = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        if (flat < 0.05D) return offset.length();
        return Math.sqrt(offset.x * offset.x + offset.z * offset.z) / flat;
    }

    public static List<Vec3> points(Vec3 start, Vec3 direction, double length, double gravity) {
        List<Vec3> points = new ArrayList<>(SEGMENTS + 1);
        points.add(start);
        if (!(length > 0.0D)) return points;
        double spacing = length / SEGMENTS;
        double walked = 0.0D;
        double t = 0.0D;
        Vec3 previous = start;
        for (int i = 0; i < MAX_SEGMENTS; i++) {
            double vy = direction.y - 2.0D * gravity * t;
            double speed = Math.sqrt(direction.x * direction.x + vy * vy + direction.z * direction.z);
            t += spacing / Math.max(speed, 1.0E-6D);
            Vec3 next = at(start, direction, gravity, t);
            double piece = previous.distanceTo(next);
            if (walked + piece >= length) {
                points.add(piece > 0.0D ? previous.lerp(next, (length - walked) / piece) : next);
                return points;
            }
            walked += piece;
            points.add(next);
            previous = next;
        }
        return points;
    }

    public static Vec3 along(List<Vec3> points, double distance) {
        double walked = 0.0D;
        for (int i = 1; i < points.size(); i++) {
            Vec3 a = points.get(i - 1);
            Vec3 b = points.get(i);
            double piece = a.distanceTo(b);
            if (walked + piece >= distance) {
                return piece > 0.0D ? a.lerp(b, (distance - walked) / piece) : b;
            }
            walked += piece;
        }
        return points.get(points.size() - 1);
    }
}
