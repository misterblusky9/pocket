package com.misterblusky9.pym.internal.scale;

import com.misterblusky9.pym.api.RefusalText;
import com.misterblusky9.pym.api.ResizeResult;
import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.api.ScaleDriver;
import com.misterblusky9.pym.api.ScaleFormat;
import com.misterblusky9.pym.api.event.ResizeFollowedEvent;
import com.misterblusky9.pym.api.spi.ScaleCoupling;
import com.misterblusky9.pym.internal.compat.simulatedcoasters.CoasterRivets;
import com.misterblusky9.pym.internal.entity.EntityScaleTracker;
import com.misterblusky9.pym.internal.extension.PymExtensions;
import com.misterblusky9.pym.internal.network.ScaleNetwork;
import com.misterblusky9.pym.internal.physics.ConstraintRefresh;
import com.misterblusky9.pym.internal.physics.ScalePhysicsTransitions;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Resizer {
    static final String CONNECTED = "pym.refusal.connected";
    static final String NOT_LOADED = "pym.refusal.not_loaded";

    public static final double DEFAULT_TICKS = 9.0D;
    private static final double REFERENCE_MASS = 5_000.0D;

    public record Request(
            ServerSubLevel subLevel,
            double scale,
            Vector3dc anchor,
            ScaleBounds bounds,
            boolean joints,
            ScalePhysicsMode mode,
            double ticks,
            ScaleDriver driver
    ) {
        public Request {
            bounds = bounds == null ? ScaleBounds.ANY : bounds;
            mode = mode == null ? ScalePhysicsMode.TRACKING : mode;
        }
    }

    public static ResizeResult submit(Request request) {
        ResizePlan plan = plan(request);
        if (plan.refusal() != null) return plan.refusal();
        commit(plan, request);
        return ResizeResult.accepted(plan.originGoal());
    }

    public static ResizeResult check(Request request) {
        ResizePlan plan = plan(request);
        return plan.refusal() != null ? plan.refusal() : ResizeResult.accepted(plan.originGoal());
    }

    static ResizePlan plan(Request request) {
        ServerSubLevel origin = request.subLevel();
        if (origin == null || origin.isRemoved() || origin.getUniqueId() == null) {
            return ResizePlan.refused(origin, ResizeResult.refused(ResizeResult.Status.UNAVAILABLE));
        }
        if (!ScaleBounds.isValid(request.scale())) {
            return ResizePlan.refused(origin, ResizeResult.refused(
                    ResizeResult.Status.INVALID_SCALE,
                    RefusalText.of("pym.refusal.invalid_scale", request.scale())));
        }
        ServerSubLevelContainer container = ServerSubLevelContainer.getContainer(origin.getLevel());
        if (container == null) {
            return ResizePlan.refused(origin, ResizeResult.refused(ResizeResult.Status.UNAVAILABLE));
        }

        double goal = ScaleSnap.snap(request.scale());
        double ratio = goal / ScaleState.getTargetScale(origin);

        Set<ServerSubLevel> members = new LinkedHashSet<>();
        ResizeResult missing = collect(container, origin, request.joints(), members);
        if (missing != null) return ResizePlan.refused(origin, missing);

        Map<ServerSubLevel, Double> goals = new LinkedHashMap<>();
        double ticks = request.ticks();
        double slowest = Double.POSITIVE_INFINITY;
        for (ServerSubLevel member : members) {
            double from = ScaleState.getTargetScale(member);
            double to = member == origin ? goal : ScaleSnap.snap(from * ratio);
            ResizeResult refusal = refusal(member, from, to, request);
            if (refusal != null) {
                return ResizePlan.refused(origin, refusal.status() == ResizeResult.Status.OUT_OF_BOUNDS
                        ? refusal.blaming(member.getUniqueId())
                        : member == origin
                        ? refusal
                        : ResizeResult.refused(refusal.status(), RefusalText.of(CONNECTED, refusal.message())));
            }
            if (!ScaleBounds.same(from, to)) goals.put(member, to);
            slowest = Math.min(slowest, massSpeed(member));
        }

        Map<Entity, Double> entityGoals = new LinkedHashMap<>();
        if (!ScaleBounds.same(ratio, 1.0D)) {
            for (ServerSubLevel member : members) {
                for (Map.Entry<Entity, ScaleBounds> follower : PymExtensions.resizeFollowers(member, request.driver()).entrySet()) {
                    Entity entity = follower.getKey();
                    if (!EntityScaleTracker.supports(entity) || !EntityScaleTracker.followsSublevel(entity)) continue;
                    double from = EntityScaleTracker.target(entity);
                    double to = clampFollower(ScaleSnap.snap(from * ratio), from, follower.getValue());
                    if (!ScaleBounds.isValid(to)) continue;
                    if (!ScaleBounds.same(from, to)) entityGoals.put(entity, to);
                }
            }
        }

        if (!Double.isFinite(ticks) || ticks < 0.0D) {
            ticks = DEFAULT_TICKS / (Double.isFinite(slowest) ? slowest : 1.0D);
        }

        return new ResizePlan(origin, goals, entityGoals, pivot(container, origin, request.anchor()), ticks, null);
    }

    static void commit(ResizePlan plan, Request request) {
        for (Map.Entry<ServerSubLevel, Double> entry : plan.goals().entrySet()) {
            ServerSubLevel member = entry.getKey();
            ScaleRecord record = ScaleState.record(member);
            record.begin(entry.getValue(), plan.ticks(), plan.pivot(),
                    member == plan.origin() ? request.driver() : null, plan.goals().size() == 1);
            ScalePhysicsTransitions.setMode(member, request.mode());
            ScaleNetwork.sendScale(member, record.current(), record.target());
        }

        int entityTicks = (int) Math.max(0.0D, Math.round(plan.ticks()));
        for (Map.Entry<Entity, Double> entry : plan.entityGoals().entrySet()) {
            if (EntityScaleTracker.set(entry.getKey(), entry.getValue(), entityTicks)) {
                NeoForge.EVENT_BUS.post(new ResizeFollowedEvent(entry.getKey(), entry.getValue()));
            }
        }
    }

    public static Set<ServerSubLevel> members(ServerSubLevel origin, boolean joints) {
        Set<ServerSubLevel> members = new LinkedHashSet<>();
        if (origin == null || origin.isRemoved() || origin.getUniqueId() == null) return members;
        ServerSubLevelContainer container = ServerSubLevelContainer.getContainer(origin.getLevel());
        if (container == null) {
            members.add(origin);
            return members;
        }
        collect(container, origin, joints, members);
        return members;
    }

    public static ResizeResult adopt(ServerSubLevel subLevel, double scale) {
        if (subLevel == null || subLevel.isRemoved()) return ResizeResult.refused(ResizeResult.Status.UNAVAILABLE);
        if (!ScaleBounds.isValid(scale)) return ResizeResult.refused(ResizeResult.Status.INVALID_SCALE);

        double canonical = ScaleSnap.snap(scale);
        ScaleState.settle(subLevel, canonical);
        ScaleMotion.setPoseScale(subLevel, canonical);
        if (!SubLevelPhysicsSystem.IN_PHYSICS_STEP
                && ServerSubLevelContainer.getContainer(subLevel.getLevel()) instanceof ServerSubLevelContainer container) {
            container.physicsSystem().getPipeline().onStatsChanged(subLevel);
            ScaleState.captureServerBounds(subLevel);
        }
        subLevel.updateLastPose();
        ScalePersistence.persist(subLevel);
        ScaleNetwork.sendScale(subLevel, canonical, canonical, true);
        return ResizeResult.accepted(canonical);
    }

    private static ResizeResult collect(
            ServerSubLevelContainer container,
            ServerSubLevel origin,
            boolean joints,
            Set<ServerSubLevel> members
    ) {
        ScaleCoupling.Graph coupling = PymExtensions.couplingGraph(container);
        Deque<ServerSubLevel> queue = new ArrayDeque<>();
        queue.add(origin);
        members.add(origin);

        while (!queue.isEmpty()) {
            ServerSubLevel current = queue.poll();
            UUID id = current.getUniqueId();

            Set<UUID> next = new LinkedHashSet<>();
            if (coupling.contains(id)) {
                if (!coupling.complete(id)) return ResizeResult.refused(ResizeResult.Status.UNAVAILABLE, NOT_LOADED);
                next.addAll(coupling.component(id));
            }
            UUID parent = SubLevelParentage.parentOf(id);
            if (parent != null && !owns(container, parent, id)) next.add(parent);
            Set<UUID> owned = PymExtensions.ownedBy(current);
            for (UUID child : SubLevelParentage.childrenOf(id)) {
                if (joints || !owned.contains(child)) next.add(child);
            }
            if (joints) {
                next.addAll(owned);
                Set<UUID> neighbours = new LinkedHashSet<>(ConstraintRefresh.conductingNeighbours(container, id));
                neighbours.addAll(PymExtensions.linkedTo(current));
                for (UUID neighbour : neighbours) {
                    if (PymExtensions.holdsScale(neighbour) || owns(container, neighbour, id)) continue;
                    next.add(neighbour);
                }
            }

            for (UUID candidate : next) {
                if (!(container.getSubLevel(candidate) instanceof ServerSubLevel member) || member.isRemoved()) {
                    if (coupling.contains(candidate)) {
                        return ResizeResult.refused(ResizeResult.Status.UNAVAILABLE, NOT_LOADED);
                    }
                    continue;
                }
                if (PymExtensions.excludesSubLevel(member)) continue;
                if (members.add(member)) queue.add(member);
            }
        }
        return null;
    }

    private static boolean owns(ServerSubLevelContainer container, UUID owner, UUID owned) {
        return container.getSubLevel(owner) instanceof ServerSubLevel subLevel
                && PymExtensions.ownedBy(subLevel).contains(owned);
    }

    private static ResizeResult refusal(
            ServerSubLevel subLevel,
            double from,
            double to,
            Request request
    ) {
        if (!ScaleBounds.isValid(to)) {
            return ResizeResult.refused(ResizeResult.Status.INVALID_SCALE,
                    RefusalText.of("pym.refusal.invalid_scale", to));
        }
        if (ScaleBounds.same(from, to)) return null;
        ScaleBounds bounds = request.bounds();
        if (!bounds.permits(from, to)) {
            return ResizeResult.refused(ResizeResult.Status.OUT_OF_BOUNDS, to < from
                    ? RefusalText.of("pym.refusal.below", ScaleFormat.compact(bounds.min()))
                    : RefusalText.of("pym.refusal.above", ScaleFormat.compact(bounds.max())));
        }
        String shrink = PlotScan.refuseShrink(subLevel, from, to);
        if (shrink != null) return ResizeResult.refused(ResizeResult.Status.BLOCKED, shrink);
        String blocked = PymExtensions.refuse(subLevel, from, to, request.driver());
        return blocked == null ? null : ResizeResult.refused(ResizeResult.Status.BLOCKED, blocked);
    }

    private static double clampFollower(double to, double from, ScaleBounds bounds) {
        if (!ScaleBounds.isValid(to)) return to;
        return Math.max(Math.min(from, bounds.min()), Math.min(Math.max(from, bounds.max()), to));
    }

    private static Pivot pivot(
            ServerSubLevelContainer container,
            ServerSubLevel origin,
            Vector3dc anchor
    ) {
        Vector3d world = PymExtensions.couplingWorldAnchor(container, origin.getUniqueId());
        if (world != null) return Pivot.fixed(world);
        if (anchor != null) return Pivot.on(origin, anchor);
        if (CoasterRivets.isRivetSubLevel(origin)) return Pivot.on(origin, CoasterRivets.attachmentAnchor(origin));
        return Pivot.on(origin, origin.logicalPose().rotationPoint());
    }

    private static double massSpeed(ServerSubLevel subLevel) {
        var tracker = subLevel.getMassTracker();
        double mass = tracker == null ? Double.NaN : tracker.getMass();
        if (!Double.isFinite(mass) || mass <= 0.0D) return 1.0D;
        return Math.max(0.20D, Math.min(1.50D, Math.cbrt(REFERENCE_MASS / Math.max(mass, 1.0D))));
    }

    private Resizer() {}
}
