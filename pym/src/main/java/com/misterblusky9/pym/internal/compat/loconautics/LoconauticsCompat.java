package com.misterblusky9.pym.internal.compat.loconautics;

import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.event.ScaleTickEvent;
import com.misterblusky9.pym.api.spi.JointConductor;
import com.misterblusky9.pym.api.spi.ScaleCoupling;
import com.misterblusky9.pym.internal.extension.PymExtensions;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

public final class LoconauticsCompat {
    private static final Logger LOG = LoggerFactory.getLogger("Pym");
    private static final String PREFIX = "com.lycoris.loconautics.trainphysics.";
    private static final Set<PhysicsConstraintHandle> GUIDES = Collections.synchronizedSet(
            Collections.newSetFromMap(new WeakHashMap<>()));
    private static boolean initialized;
    private static volatile boolean available;

    private LoconauticsCompat() {}

    private static final class Native {
        static final Method WHEELS = method("wheels.GhostWheelBodies", "wheelBodiesOf", UUID.class);
        static final Method PARENT = method("wheels.GhostWheelBodies", "parentCarOf", UUID.class);
        static final Method RELEASE_GLUE = method("glue.RailGlue", "releaseConstraint", UUID.class);
        static final Method RELEASE_SUPPORTS = method("glue.WheelSupports", "release", UUID.class);
        static final Method ALL = method("state.SableTrainRegistry", "all");
        static final Method CAR = method("SableTrain", "car");
        static final Method DERAILED = method("SableTrain", "isDerailed");
        static final Method OFF_TRACK = method("SableTrain", "isBogeyOffTrack", BlockPos.class);
        static final Method LEVEL = method("SableTrain", "level");
        static final Method ID = method("SableTrain$Car", "subLevelId");
        static final Method BOGEYS = method("SableTrain$Car", "bogeys");
        static final Method CARRIAGE = method("SableTrain$Car", "carriage");
        static final Method RAIL = method("SableTrain$Bogey", "rail");
        static final Method LOCAL_POS = method("SableTrain$Bogey", "localPos");
        static final Class<?> REASON = nativeClass("DerailReason");
        static final Method DERAIL = method("SableTrain", "setDerailed", boolean.class, REASON);
        static final Object TRACK_MISSING = reason();

        private static Object reason() {
            try {
                return REASON.getField("TRACK_MISSING").get(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("DerailReason.TRACK_MISSING", e);
            }
        }
    }

    private static Class<?> nativeClass(String name) {
        try {
            return Class.forName(PREFIX + name, false, LoconauticsCompat.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(name, e);
        }
    }

    private static Method method(String owner, String name, Class<?>... params) {
        try {
            return nativeClass(owner).getMethod(name, params);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(owner + "." + name, e);
        }
    }

    private static Object invoke(Method method, Object receiver, Object... args) {
        try {
            return method.invoke(receiver, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Loconautics call failed: " + method, e);
        }
    }

    private static Object call(Method method, Object... args) {
        return invoke(method, null, args);
    }

    public static void init() {
        if (initialized) return;
        initialized = true;
        try {
            Native.TRACK_MISSING.getClass();
        } catch (Throwable t) {
            String version = ModList.get().getModContainerById("loconautics")
                    .map(mod -> mod.getModInfo().getVersion().toString()).orElse("?");
            LOG.warn("Loconautics {} no longer has {}, so Pym's train wheel scaling, resize carrying and scale derailing are off until it is updated",
                    version, rootMessage(t));
            return;
        }
        available = true;
        PymExtensions.register((JointConductor) joint -> !GUIDES.contains(joint.handle()));
        PymExtensions.coupling(LoconauticsCompat::wheelGraph);
        PymExtensions.ownership(LoconauticsCompat::followers);
        NeoForge.EVENT_BUS.addListener(LoconauticsCompat::afterScaleTick);
    }

    private static String rootMessage(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) {
            if (root instanceof IllegalStateException && root.getMessage() != null) return root.getMessage();
            root = root.getCause();
        }
        return String.valueOf(root.getMessage());
    }

    public static PhysicsConstraintHandle guide(PhysicsConstraintHandle handle) {
        if (handle != null) GUIDES.add(handle);
        return handle;
    }

    @SuppressWarnings("unchecked")
    private static Collection<UUID> wheels(UUID parent) {
        return (Collection<UUID>) call(Native.WHEELS, parent);
    }

    private static UUID parent(UUID wheel) {
        return (UUID) call(Native.PARENT, wheel);
    }

    private static ScaleCoupling.Graph wheelGraph(SubLevelContainer raw) {
        if (!(raw instanceof ServerSubLevelContainer container)) return ScaleCoupling.Graph.EMPTY;
        Map<UUID, Set<UUID>> groups = new HashMap<>();
        for (ServerSubLevel body : container.getAllSubLevels()) {
            UUID id = body.getUniqueId();
            if (id == null || body.isRemoved()) continue;
            UUID owner = parent(id);
            if (owner == null) owner = id;
            Collection<UUID> children = wheels(owner);
            if (children.isEmpty() && owner.equals(id)) continue;
            Set<UUID> group = groups.computeIfAbsent(owner, key -> new LinkedHashSet<>());
            group.add(owner);
            group.add(id);
            group.addAll(children);
        }
        Map<UUID, Set<UUID>> byId = new HashMap<>();
        for (Set<UUID> group : groups.values()) {
            Set<UUID> immutable = Set.copyOf(group);
            group.forEach(id -> byId.put(id, immutable));
        }
        return new ScaleCoupling.Graph() {
            @Override public Set<UUID> members() { return Set.copyOf(byId.keySet()); }
            @Override public Set<UUID> component(UUID origin) { return byId.getOrDefault(origin, Set.of(origin)); }
            @Override public boolean complete(UUID origin) {
                return component(origin).stream()
                        .allMatch(id -> container.getSubLevel(id) instanceof ServerSubLevel body && !body.isRemoved());
            }
        };
    }

    public static void inheritWheel(ServerSubLevel parent, ServerSubLevel wheel) {
        if (wheel == null || wheel.isRemoved()) return;
        double scale = TrainScale.of(parent);
        if (TrainScale.same(scale, TrainScale.of(wheel))) return;
        BlockPos pos = wheel.getPlot().getCenterBlock();
        Vector3d local = new Vector3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        Vector3d before = wheel.logicalPose().transformPosition(new Vector3d(local));
        if (!Pym.resize().request(wheel).scaleTo(scale).immediate().submit().accepted()) {
            throw new IllegalStateException("Unable to inherit Loconautics wheel scale");
        }
        Vector3d after = wheel.logicalPose().transformPosition(new Vector3d(local));
        Vector3d position = new Vector3d(wheel.logicalPose().position()).add(before.sub(after));
        ServerSubLevelContainer container = SubLevelContainer.getContainer(wheel.getLevel());
        if (container == null) throw new IllegalStateException("Wheel has no server container");
        container.physicsSystem().getPipeline().teleport(wheel, position, wheel.logicalPose().orientation());
        wheel.logicalPose().position().set(position);
        wheel.updateBoundingBox();
        wheel.updateLastPose();
    }

    private static List<LoconauticsRailAccess> rails(Object train) {
        Object car = invoke(Native.CAR, train);
        List<LoconauticsRailAccess> rails = new ArrayList<>();
        for (Object bogey : (List<?>) invoke(Native.BOGEYS, car)) {
            if ((boolean) invoke(Native.OFF_TRACK, train, invoke(Native.LOCAL_POS, bogey))) continue;
            if (invoke(Native.RAIL, bogey) instanceof LoconauticsRailAccess access) rails.add(access);
        }
        if (rails.isEmpty() && invoke(Native.CARRIAGE, car) instanceof LoconauticsRailAccess access) rails.add(access);
        return rails;
    }

    public static boolean fitsScale(ServerSubLevel body, LoconauticsRailAccess rail) {
        if (!rail.pym$hasBothEdges()) return true;
        double car = TrainScale.railing(body);
        return TrainScale.fits(car, rail.pym$leadingScale()) && TrainScale.fits(car, rail.pym$trailingScale());
    }

    public static boolean suspendDrive(ServerSubLevel body, Object train) {
        if (!available) return false;
        if (resizing(body)) return true;
        for (LoconauticsRailAccess rail : rails(train)) {
            ServerSubLevel a = rail.pym$leadingHost();
            ServerSubLevel b = rail.pym$trailingHost();
            if ((a != null && resizing(a)) || (b != null && resizing(b))) return true;
        }
        return false;
    }

    private static Collection<UUID> followers(ServerSubLevel host) {
        Set<UUID> result = new LinkedHashSet<>();
        for (Object train : (Collection<?>) call(Native.ALL)) {
            if (invoke(Native.LEVEL, train) != host.getLevel() || (boolean) invoke(Native.DERAILED, train)) continue;
            List<LoconauticsRailAccess> rails = rails(train);
            if (rails.isEmpty() || !rails.stream().allMatch(rail -> rail.pym$hasBothEdges()
                    && rail.pym$leadingHost() == host && rail.pym$trailingHost() == host)) continue;
            UUID id = (UUID) invoke(Native.ID, invoke(Native.CAR, train));
            if (id != null && !host.getUniqueId().equals(id)) result.add(id);
        }
        return result;
    }

    private static void afterScaleTick(ScaleTickEvent event) {
        ServerSubLevelContainer container = event.container();
        for (Object train : List.copyOf((Collection<?>) call(Native.ALL))) {
            if (invoke(Native.LEVEL, train) != container.getLevel() || (boolean) invoke(Native.DERAILED, train)) continue;
            UUID id = (UUID) invoke(Native.ID, invoke(Native.CAR, train));
            if (!(container.getSubLevel(id) instanceof ServerSubLevel body) || body.isRemoved()) continue;
            if (suspendDrive(body, train)) continue;
            if (rails(train).stream().anyMatch(rail -> !fitsScale(body, rail))) {
                releaseRailGuides(body);
                invoke(Native.DERAIL, train, true, Native.TRACK_MISSING);
            }
        }
    }

    public static boolean resizing(ServerSubLevel body) {
        return !Pym.scale().isSettled(body);
    }

    public static void releaseRailGuides(ServerSubLevel body) {
        if (!available) return;
        UUID id = body.getUniqueId();
        call(Native.RELEASE_GLUE, id);
        call(Native.RELEASE_SUPPORTS, id);
    }
}
