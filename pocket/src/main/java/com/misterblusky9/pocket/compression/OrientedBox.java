package com.misterblusky9.pocket.compression;

import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

public final class OrientedBox {
    private static final double OVERLAP_EPSILON = 1.0E-4D;
    private static final double AXIS_EPSILON = 1.0E-9D;
    private static final Vector3d[] WORLD_AXES = {
            new Vector3d(1.0D, 0.0D, 0.0D), new Vector3d(0.0D, 1.0D, 0.0D), new Vector3d(0.0D, 0.0D, 1.0D)};

    private final Vector3d centre;
    private final Vector3d[] axes;
    private final double[] half;

    private OrientedBox(Vector3d centre, Vector3d[] axes, double[] half) {
        this.centre = centre;
        this.axes = axes;
        this.half = half;
    }

    public static OrientedBox of(AABB box) {
        return new OrientedBox(
                new Vector3d((box.minX + box.maxX) * 0.5D, (box.minY + box.maxY) * 0.5D, (box.minZ + box.maxZ) * 0.5D),
                WORLD_AXES,
                new double[] {box.getXsize() * 0.5D, box.getYsize() * 0.5D, box.getZsize() * 0.5D});
    }

    public static OrientedBox of(@Nullable Pose3dc pose, AABB local) {
        if (pose == null) return of(local);
        Vector3d localCentre = new Vector3d(
                (local.minX + local.maxX) * 0.5D, (local.minY + local.maxY) * 0.5D, (local.minZ + local.maxZ) * 0.5D);
        Vector3d centre = pose.transformPosition(new Vector3d(localCentre));
        double[] localHalf = {local.getXsize() * 0.5D, local.getYsize() * 0.5D, local.getZsize() * 0.5D};
        Vector3d[] axes = new Vector3d[3];
        double[] half = new double[3];
        for (int i = 0; i < 3; i++) {
            Vector3d tip = pose.transformPosition(new Vector3d(localCentre).add(WORLD_AXES[i]));
            Vector3d axis = tip.sub(centre);
            double length = axis.length();
            if (!(length > AXIS_EPSILON) || !Double.isFinite(length)) {
                axes[i] = new Vector3d(WORLD_AXES[i]);
                half[i] = localHalf[i];
                continue;
            }
            axes[i] = axis.div(length);
            half[i] = localHalf[i] * length;
        }
        return new OrientedBox(centre, axes, half);
    }

    public AABB bounds() {
        double[] reach = new double[3];
        for (int world = 0; world < 3; world++) {
            for (int i = 0; i < 3; i++) reach[world] += Math.abs(this.axes[i].get(world)) * this.half[i];
        }
        return new AABB(this.centre.x - reach[0], this.centre.y - reach[1], this.centre.z - reach[2],
                this.centre.x + reach[0], this.centre.y + reach[1], this.centre.z + reach[2]);
    }

    public Vector3d centre() {
        return new Vector3d(this.centre);
    }

    public Vector3d[] corners() {
        Vector3d[] corners = new Vector3d[8];
        for (int i = 0; i < 8; i++) {
            Vector3d corner = new Vector3d(this.centre);
            for (int axis = 0; axis < 3; axis++) {
                double sign = (i & (1 << axis)) == 0 ? -1.0D : 1.0D;
                corner.fma(sign * this.half[axis], this.axes[axis]);
            }
            corners[i] = corner;
        }
        return corners;
    }

    public boolean overlaps(AABB box) {
        return overlaps(of(box));
    }

    public boolean overlaps(OrientedBox other) {
        Vector3d offset = new Vector3d(other.centre).sub(this.centre);
        for (Vector3d axis : this.axes) {
            if (separates(axis, offset, other)) return false;
        }
        for (Vector3d axis : other.axes) {
            if (separates(axis, offset, other)) return false;
        }
        Vector3d cross = new Vector3d();
        for (Vector3d mine : this.axes) {
            for (Vector3d theirs : other.axes) {
                mine.cross(theirs, cross);
                double length = cross.length();
                if (length < 1.0E-6D) continue;
                if (separates(new Vector3d(cross).div(length), offset, other)) return false;
            }
        }
        return true;
    }

    private boolean separates(Vector3d axis, Vector3d offset, OrientedBox other) {
        return Math.abs(offset.dot(axis)) >= radius(axis) + other.radius(axis) - OVERLAP_EPSILON;
    }

    private double radius(Vector3d axis) {
        double radius = 0.0D;
        for (int i = 0; i < 3; i++) radius += Math.abs(this.axes[i].dot(axis)) * this.half[i];
        return radius;
    }
}
