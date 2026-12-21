package com.misterblusky9.pocket.compression;

import com.misterblusky9.pym.api.Detached;
import com.misterblusky9.pym.api.Hosted;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

public final class WideBeam {
    private static final double SMALL_CRAFT = 1.0D;
    private static final double CUT_EPSILON = 1.0E-3D;
    private static final int RING_RAYS = 8;

    public record Trace(
            Vec3 start,
            Vec3 direction,
            double length,
            double maxLength,
            double radius,
            @Nullable BlockHitResult feed,
            @Nullable SubLevel subLevel,
            @Nullable BlockPos subLevelPos,
            @Nullable LivingEntity entity
    ) {
        public double localLength(double localMax) {
            return this.maxLength <= 0.0D ? 0.0D : this.length / this.maxLength * localMax;
        }
    }

    private WideBeam() {}

    public static Trace cast(
            Level level,
            BlockPos hostPos,
            Vec3 localStart,
            Vec3 localDirection,
            double localLength,
            double localRadius
    ) {
        SubLevel host = Sable.HELPER.getContaining(level, hostPos);
        Vec3 start = toWorld(host, localStart);
        Vec3 far = toWorld(host, localStart.add(localDirection.scale(localLength)));
        Vec3 axis = far.subtract(start);
        double maxLength = axis.length();
        if (!(maxLength > 1.0E-6D) || !Double.isFinite(maxLength) || localLength <= 0.0D) {
            return new Trace(start, localDirection, 0.0D, 0.0D, 0.0D, null, null, null, null);
        }
        Vec3 direction = axis.scale(1.0D / maxLength);
        double radius = localRadius * maxLength / localLength;

        double length = maxLength;
        BlockHitResult feed = null;
        SubLevel struck = null;
        BlockPos struckPos = null;

        BlockHitResult centre = level.clip(new ClipContext(
                start, far, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
        BlockHitResult lens = LensPick.pick(level, centre);
        if (lens != null) centre = lens;
        if (centre != null && centre.getType() != HitResult.Type.MISS) {
            double distance = start.distanceTo(EntityCompressionTargeting.worldPoint(level, centre));
            if (Double.isFinite(distance) && distance < length) {
                length = distance;
                feed = centre;
                SubLevel owner = Sable.HELPER.getContaining(level, centre.getBlockPos());
                if (owner != null && owner != host && !ShrinkSturdy.at(level, centre.getBlockPos())) {
                    struck = owner;
                    struckPos = centre.getBlockPos().immutable();
                }
            }
        }

        List<SubLevel> nearby = nearby(level, host, start, direction, length, radius);
        if (!nearby.isEmpty()) {
            Vec3 side = perpendicular(direction);
            Vec3 up = direction.cross(side).normalize();
            for (int i = 0; i < RING_RAYS; i++) {
                double angle = Math.PI * 2.0D * i / RING_RAYS;
                double reach = (i % 2 == 0 ? 1.0D : Math.sqrt(0.5D)) * radius;
                Vec3 offset = side.scale(Math.cos(angle) * reach).add(up.scale(Math.sin(angle) * reach));
                Vec3 from = start.add(offset);
                ClipContext ring = new ClipContext(from, from.add(direction.scale(length)),
                        ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty());
                if (!((Object) ring instanceof ClipContextExtension extension)) break;
                extension.sable$setIgnoreMainLevel(true);
                extension.sable$setSubLevelIgnoring(candidate -> !nearby.contains(candidate));

                BlockHitResult hit = level.clip(ring);
                if (hit == null || hit.getType() == HitResult.Type.MISS) continue;
                SubLevel owner = Sable.HELPER.getContaining(level, hit.getBlockPos());
                if (owner == null || owner == host) continue;
                boolean sturdy = ShrinkSturdy.at(level, hit.getBlockPos());
                if (sturdy && feed != null && hit.getBlockPos().equals(feed.getBlockPos())) continue;
                double distance = from.distanceTo(EntityCompressionTargeting.worldPoint(level, hit));
                if (!Double.isFinite(distance) || distance >= length - CUT_EPSILON) continue;
                length = distance;
                feed = null;
                struck = sturdy ? null : owner;
                struckPos = sturdy ? null : hit.getBlockPos().immutable();
            }

            for (SubLevel subLevel : nearby) {
                BoundingBox3dc bounds = subLevel.boundingBox();
                if (bounds == null) continue;
                double extent = Math.max(bounds.maxX() - bounds.minX(),
                        Math.max(bounds.maxY() - bounds.minY(), bounds.maxZ() - bounds.minZ()));
                if (extent > SMALL_CRAFT) continue;
                BlockPos centrePos = centreOf(subLevel);
                if (centrePos == null || ShrinkSturdy.at(level, centrePos)) continue;
                double distance = entry(box(bounds).inflate(radius), start, direction, length);
                if (distance < 0.0D || distance >= length - CUT_EPSILON) continue;
                length = distance;
                feed = null;
                struck = subLevel;
                struckPos = centrePos;
            }
        }

        LivingEntity entity = null;
        EntityCompressionTargeting.Target target =
                EntityCompressionTargeting.findInBeam(level, start, direction, length, radius);
        if (target != null && target.entity() instanceof LivingEntity living) {
            double distance = start.distanceTo(target.hitPos());
            if (Sable.HELPER.getContaining(living) == null) {
                double surface = entry(living.getBoundingBox(), start, direction, length);
                if (surface >= 0.0D) distance = surface;
            }
            if (Double.isFinite(distance) && distance < length - CUT_EPSILON) {
                length = Math.max(0.0D, distance);
                entity = living;
                feed = null;
                struck = null;
                struckPos = null;
            }
        }

        return new Trace(start, direction, length, maxLength, radius, feed, struck, struckPos, entity);
    }

    public static Trace arc(
            Level level,
            BlockPos hostPos,
            Vec3 localStart,
            Vec3 localDirection,
            double localLength,
            double localGravity
    ) {
        SubLevel host = Sable.HELPER.getContaining(level, hostPos);
        Vec3 start = toWorld(host, localStart);
        Vec3 far = toWorld(host, localStart.add(localDirection.scale(localLength)));
        Vec3 axis = far.subtract(start);
        double maxLength = axis.length();
        if (!(maxLength > 1.0E-6D) || !Double.isFinite(maxLength) || localLength <= 0.0D) {
            return new Trace(start, localDirection, 0.0D, 0.0D, 0.0D, null, null, null, null);
        }
        Vec3 direction = axis.scale(1.0D / maxLength);
        List<Vec3> path = localGravity > 0.0D
                ? CannonArc.points(start, direction, maxLength, localGravity * localLength / maxLength)
                : List.of(start, far);
        double walked = 0.0D;
        for (int i = 1; i < path.size(); i++) {
            Vec3 from = path.get(i - 1);
            Vec3 to = path.get(i);
            Vec3 piece = to.subtract(from);
            double span = piece.length();
            if (span < 1.0E-9D) continue;
            Vec3 heading = piece.scale(1.0D / span);

            EntityCompressionTargeting.Target aimed =
                    EntityCompressionTargeting.findAlong(level, from, heading, span, null, false);
            if (aimed != null && aimed.entity() instanceof LivingEntity living) {
                double distance = walked + Math.min(span, from.distanceTo(aimed.hitPos()));
                return new Trace(start, direction, Math.min(maxLength, distance), maxLength, 0.0D,
                        null, null, null, living);
            }

            BlockHitResult hit = level.clip(new ClipContext(
                    from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit != null && hit.getType() != HitResult.Type.MISS) {
                BlockHitResult lens = LensPick.pick(level, hit);
                double reached = from.distanceTo(EntityCompressionTargeting.worldPoint(level, hit));
                double length = Double.isFinite(reached) ? Math.min(maxLength, walked + Math.min(span, reached)) : maxLength;
                SubLevel owner = Sable.HELPER.getContaining(level, hit.getBlockPos());
                boolean struck = owner != null && owner != host && !ShrinkSturdy.at(level, hit.getBlockPos());
                return new Trace(start, direction, length, maxLength, 0.0D, lens != null ? lens : hit,
                        struck ? owner : null, struck ? hit.getBlockPos().immutable() : null, null);
            }
            walked += span;
        }
        return new Trace(start, direction, maxLength, maxLength, 0.0D, null, null, null, null);
    }

    private static List<SubLevel> nearby(
            Level level, @Nullable SubLevel host, Vec3 start, Vec3 direction, double length, double radius
    ) {
        List<SubLevel> found = new ArrayList<>();
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return found;
        for (SubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel == host || subLevel.isRemoved()) continue;
            if (!Hosted.editable(subLevel) || !Detached.rules(subLevel).interact()) continue;
            BoundingBox3dc bounds = subLevel.boundingBox();
            if (bounds == null) continue;
            if (entry(box(bounds).inflate(radius), start, direction, length) >= 0.0D) found.add(subLevel);
        }
        return found;
    }

    private static double entry(AABB box, Vec3 start, Vec3 direction, double length) {
        if (box.contains(start)) return 0.0D;
        return box.clip(start, start.add(direction.scale(length)))
                .map(start::distanceTo)
                .orElse(-1.0D);
    }

    private static AABB box(BoundingBox3dc bounds) {
        return new AABB(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ());
    }

    private static @Nullable BlockPos centreOf(SubLevel subLevel) {
        var plot = subLevel.getPlot().getBoundingBox();
        if (plot == null) return null;
        return new BlockPos(
                (plot.minX() + plot.maxX()) / 2,
                (plot.minY() + plot.maxY()) / 2,
                (plot.minZ() + plot.maxZ()) / 2
        );
    }

    private static Vec3 perpendicular(Vec3 direction) {
        Vec3 reference = Math.abs(direction.y) < 0.9D ? new Vec3(0.0D, 1.0D, 0.0D) : new Vec3(1.0D, 0.0D, 0.0D);
        return reference.cross(direction).normalize();
    }

    private static Vec3 toWorld(@Nullable SubLevel host, Vec3 local) {
        if (host == null || host.isRemoved()) return local;
        Vector3d world = host.logicalPose().transformPosition(new Vector3d(local.x, local.y, local.z));
        return new Vec3(world.x, world.y, world.z);
    }
}
