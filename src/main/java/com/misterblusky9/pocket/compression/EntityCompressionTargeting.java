package com.misterblusky9.pocket.compression;

import com.misterblusky9.pocket.mixin.LevelEntityGetterAccessor;
import com.misterblusky9.pym.api.Pym;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.util.SubLevelInclusiveLevelEntityGetter;
import com.misterblusky9.pym.api.ScaleBounds;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class EntityCompressionTargeting {
    public record Target(Entity entity, Vec3 hitPos) {}

    private static final double THIN_INFLATE = 0.3D;

    private record Query(double range, boolean decorations) {}

    private static Level cachedLevel;
    private static Player cachedPlayer;
    private static long cachedTick = Long.MIN_VALUE;
    private static final Map<Query, Target> cachedTargets = new HashMap<>();

    private EntityCompressionTargeting() {}

    public static @Nullable Target find(Player player, double range) {
        return find(player, range, false);
    }

    public static @Nullable Target find(Player player, double range, boolean decorations) {
        if (player == null || range <= 0.0D || !Pym.entities().available()) return null;

        Level level = player.level();
        if (!level.isClientSide) return findUncached(player, range, decorations);

        long tick = level.getGameTime();
        if (cachedLevel != level || cachedPlayer != player || cachedTick != tick) {
            cachedTargets.clear();
            cachedLevel = level;
            cachedPlayer = player;
            cachedTick = tick;
        }

        Query query = new Query(range, decorations);
        if (cachedTargets.containsKey(query)) return cachedTargets.get(query);

        Target result = findUncached(player, range, decorations);
        cachedTargets.put(query, result);
        return result;
    }

    private static @Nullable Target findUncached(Player player, double range, boolean decorations) {
        return findAlong(player.level(), player.getEyePosition(1.0F), player.getViewVector(1.0F),
                range, player, decorations);
    }

    public static @Nullable Target findAlong(
            Level level, Vec3 start, Vec3 look, double range, @Nullable Entity exclude, boolean decorations
    ) {
        return search(level, start, look, range, exclude, decorations, THIN_INFLATE, ClipContext.Block.COLLIDER, false);
    }

    public static @Nullable Target findInBeam(Level level, Vec3 start, Vec3 look, double range, double radius) {
        return search(level, start, look, range, null, false, radius, ClipContext.Block.VISUAL, true);
    }

    private static @Nullable Target search(
            Level level, Vec3 start, Vec3 look, double range, @Nullable Entity exclude, boolean decorations,
            double inflate, ClipContext.Block blocks, boolean worldInflate
    ) {
        if (level == null || range <= 0.0D || !Pym.entities().available()) return null;
        Vec3 end = start.add(look.scale(range));

        BlockHitResult blockHit = level.clip(exclude == null
                ? new ClipContext(start, end, blocks, ClipContext.Fluid.NONE,
                        net.minecraft.world.phys.shapes.CollisionContext.empty())
                : new ClipContext(start, end, blocks, ClipContext.Fluid.NONE, exclude));
        Search search = new Search(blockHit == null || blockHit.getType() == HitResult.Type.MISS
                ? range * range
                : start.distanceToSqr(worldPoint(level, blockHit)));

        Predicate<Entity> eligible = entity -> entity != exclude
                && entity.isAlive()
                && !entity.isSpectator()
                && entity instanceof LivingEntity
                && (decorations || !(entity instanceof ArmorStand));

        AABB worldSearch = new AABB(start, end).inflate(1.0D + inflate);
        LevelEntityGetter<Entity> getter = ((LevelEntityGetterAccessor) level).pocket$getEntities();
        query(getter, worldSearch, candidate -> {
            if (!eligible.test(candidate) || Sable.HELPER.getContaining(candidate) != null) return;
            AABB hitBox = candidate.getBoundingBox().inflate(pad(candidate, inflate, worldInflate));
            Optional<Vec3> point = worldInflate && hitBox.contains(start) ? Optional.of(start) : hitBox.clip(start, end);
            point.ifPresent(hit -> search.offer(candidate, hit, start.distanceToSqr(hit)));
        });

        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return search.result();
        for (SubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel.isRemoved()) continue;
            BoundingBox3dc bounds = subLevel.boundingBox();
            if (bounds == null) continue;
            AABB box = new AABB(bounds.minX(), bounds.minY(), bounds.minZ(),
                    bounds.maxX(), bounds.maxY(), bounds.maxZ()).inflate(2.0D);
            Vec3 entry = box.contains(start) ? start : box.clip(start, end).orElse(null);
            if (entry == null) continue;
            Vec3 exit = box.contains(end) ? end : box.clip(end, start).orElse(end);

            Vec3 localStart = toLocal(subLevel, start);
            Vec3 localEnd = toLocal(subLevel, end);
            Vec3 localEntry = toLocal(subLevel, entry);
            Vec3 localExit = toLocal(subLevel, exit);
            if (!finite(localStart) || !finite(localEnd) || !finite(localEntry) || !finite(localExit)) continue;
            double localInflate = worldInflate
                    ? inflate * localStart.distanceTo(localEnd) / Math.max(1.0E-9D, start.distanceTo(end))
                    : inflate;

            query(getter, new AABB(localEntry, localExit).inflate(1.0D + localInflate), candidate -> {
                if (!eligible.test(candidate) || Sable.HELPER.getContaining(candidate) != subLevel) return;
                AABB hitBox = candidate.getBoundingBox().inflate(pad(candidate, localInflate, worldInflate));
                Optional<Vec3> point = worldInflate && hitBox.contains(localStart)
                        ? Optional.of(localStart)
                        : hitBox.clip(localStart, localEnd);
                point.ifPresent(hit -> {
                    Vec3 world = toWorld(subLevel, hit);
                    search.offer(candidate, world, start.distanceToSqr(world));
                });
            });
        }

        return search.result();
    }

    private static double pad(Entity candidate, double inflate, boolean worldInflate) {
        if (worldInflate) return inflate;
        double scale = Pym.entities().scaleOf(candidate);
        return ScaleBounds.isValid(scale) && scale < 1.0D ? inflate * scale : inflate;
    }

    private static void query(LevelEntityGetter<Entity> getter, AABB box, Consumer<Entity> visitor) {
        if (getter instanceof SubLevelInclusiveLevelEntityGetter<Entity> sable) {
            sable.getIgnoringSubLevels(box, visitor);
        } else {
            getter.get(box, visitor);
        }
    }

    public static double scale(Entity entity) {
        return entity == null ? 1.0D : Pym.entities().scaleOf(entity) * containerScale(entity);
    }

    public static double targetScale(Entity entity) {
        return entity == null ? 1.0D : Pym.entities().target(entity) * containerScale(entity);
    }

    public static boolean carriedNearby(Player player, double range, double scale) {
        if (player == null || range <= 0.0D || !ScaleBounds.isValid(scale)) return false;
        Level level = player.level();
        AABB reach = new AABB(player.getEyePosition(1.0F), player.getEyePosition(1.0F)).inflate(range);

        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container != null) {
            for (SubLevel subLevel : container.getAllSubLevels()) {
                if (subLevel.isRemoved()) continue;
                BoundingBox3dc bounds = subLevel.boundingBox();
                if (bounds == null || !reach.intersects(bounds.minX(), bounds.minY(), bounds.minZ(),
                        bounds.maxX(), bounds.maxY(), bounds.maxZ())) continue;
                if (matches(scale, Pym.scale().settled(subLevel))
                        || matches(scale, Pym.scale().of(subLevel))
                        || subLevel instanceof ServerSubLevel server
                                && matches(scale, Pym.scale().target(server))) return true;
            }
        }

        if (!Pym.entities().available()) return false;
        boolean[] found = {false};
        LevelEntityGetter<Entity> getter = ((LevelEntityGetterAccessor) level).pocket$getEntities();
        Consumer<Entity> visitor = candidate -> {
            if (found[0] || candidate == player || !candidate.isAlive() || candidate.isSpectator()
                    || !(candidate instanceof LivingEntity)) return;
            double holder = containerScale(candidate);
            found[0] = matches(scale, Pym.entities().scaleOf(candidate) * holder)
                    || matches(scale, Pym.entities().target(candidate) * holder);
        };
        query(getter, reach, candidate -> {
            if (Sable.HELPER.getContaining(candidate) == null) visitor.accept(candidate);
        });
        if (found[0] || container == null) return found[0];
        for (SubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel.isRemoved()) continue;
            BoundingBox3dc bounds = subLevel.boundingBox();
            BoundingBox3ic plot = subLevel.getPlot().getBoundingBox();
            if (bounds == null || plot == null || !reach.intersects(bounds.minX(), bounds.minY(), bounds.minZ(),
                    bounds.maxX(), bounds.maxY(), bounds.maxZ())) continue;
            query(getter, new AABB(plot.minX(), plot.minY(), plot.minZ(),
                    plot.maxX() + 1.0D, plot.maxY() + 1.0D, plot.maxZ() + 1.0D).inflate(1.0D), candidate -> {
                if (Sable.HELPER.getContaining(candidate) == subLevel) visitor.accept(candidate);
            });
            if (found[0]) return true;
        }
        return false;
    }

    private static boolean matches(double picked, double actual) {
        return ScaleBounds.isValid(actual) && Math.abs(picked - actual) <= 1.0E-3D * Math.max(picked, actual);
    }

    public static double containerScale(Entity entity) {
        if (!(entity instanceof ArmorStand || entity instanceof HangingEntity || entity instanceof Display)) return 1.0D;
        SubLevel subLevel = Sable.HELPER.getContaining(entity);
        if (subLevel == null || subLevel.isRemoved()) return 1.0D;
        double scale = Pym.scale().of(subLevel);
        return ScaleBounds.isValid(scale) ? scale : 1.0D;
    }

    static Vec3 worldPoint(Level level, BlockHitResult hit) {
        SubLevel subLevel = Sable.HELPER.getContaining(level, hit.getBlockPos());
        return subLevel == null ? hit.getLocation() : toWorld(subLevel, hit.getLocation());
    }

    private static Vec3 toLocal(SubLevel subLevel, Vec3 world) {
        Vector3d local = subLevel.logicalPose().transformPositionInverse(new Vector3d(world.x, world.y, world.z));
        return new Vec3(local.x, local.y, local.z);
    }

    private static boolean finite(Vec3 v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }

    private static Vec3 toWorld(SubLevel subLevel, Vec3 local) {
        Vector3d world = subLevel.logicalPose().transformPosition(new Vector3d(local.x, local.y, local.z));
        return new Vec3(world.x, world.y, world.z);
    }


    private static final class Search {
        private double nearestDistanceSq;
        private Entity nearest;
        private Vec3 nearestPoint;

        private Search(double limitSq) {
            this.nearestDistanceSq = limitSq;
        }

        private Target result() {
            return this.nearest == null ? null : new Target(this.nearest, this.nearestPoint);
        }

        private void offer(Entity entity, Vec3 point, double distanceSq) {
            if (distanceSq >= this.nearestDistanceSq) return;
            this.nearestDistanceSq = distanceSq;
            this.nearest = entity;
            this.nearestPoint = point;
        }
    }
}
