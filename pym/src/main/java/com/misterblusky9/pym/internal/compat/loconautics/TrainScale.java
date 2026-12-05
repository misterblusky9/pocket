package com.misterblusky9.pym.internal.compat.loconautics;

import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.drive.SableTrainDriver;
import com.lycoris.loconautics.trainphysics.rail.RailSeams;
import com.lycoris.loconautics.trainphysics.state.SableTrainRegistry;
import com.misterblusky9.pym.internal.config.PymConfig;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import com.simibubi.create.content.trains.graph.TrackGraphLocation;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.ArrayDeque;

public final class TrainScale {
    private static final ThreadLocal<ArrayDeque<Double>> CARS = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<ArrayDeque<Double>> SEARCHES = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<Vec3> ORIGIN = new ThreadLocal<>();

    private TrainScale() {}

    public static double of(Pose3dc pose) {
        if (pose == null) return ScaleBounds.FULL;
        double scale = pose.scale().x();
        return Double.isFinite(scale) && scale > 0.0D ? scale : ScaleBounds.FULL;
    }

    public static double of(SubLevel subLevel) {
        return subLevel == null ? ScaleBounds.FULL : of(subLevel.logicalPose());
    }

    public static Vector3d lengthen(SubLevel subLevel, Vector3d local) {
        double scale = of(subLevel);
        return scale == ScaleBounds.FULL ? local : local.mul(scale);
    }

    public static Vector3d direction(Pose3dc pose, Vector3d scaled) {
        double scale = of(pose);
        return scale == ScaleBounds.FULL ? scaled : scaled.div(scale);
    }

    public static Vec3 direction(Pose3dc pose, Vec3 scaled) {
        double scale = of(pose);
        return scale == ScaleBounds.FULL || scaled == null ? scaled : scaled.scale(1.0D / scale);
    }

    public static Vector3d inverseDirection(Pose3dc pose, Vector3d scaled) {
        double scale = of(pose);
        return scale == ScaleBounds.FULL ? scaled : scaled.mul(scale);
    }

    public static Vec3 inverseDirection(Pose3dc pose, Vec3 scaled) {
        double scale = of(pose);
        return scale == ScaleBounds.FULL || scaled == null ? scaled : scaled.scale(scale);
    }

    public static boolean fits(double car, double track) {
        if (Double.isNaN(car) || Double.isNaN(track)) return true;
        double low = Math.min(car, track);
        double high = Math.max(car, track);
        if (low <= 0.0D) return false;
        return high / low <= 1.0D + PymConfig.loconauticsTrackScaleTolerance() + ScaleBounds.EPSILON;
    }

    public static boolean same(double a, double b) {
        return Math.abs(a - b) <= ScaleBounds.EPSILON * Math.max(a, b);
    }

    public static double railing(SubLevel subLevel) {
        if (subLevel == null || subLevel.isRemoved()) return ScaleBounds.FULL;
        return Pym.scale().isSettled(subLevel) ? Pym.scale().of(subLevel) : Double.NaN;
    }

    public static double railingAt(Level level, BlockPos pos) {
        return railing(level == null || pos == null ? null : Sable.HELPER.getContaining(level, pos));
    }

    public static double railingAt(TrackNodeLocation location) {
        if (location == null) return ScaleBounds.FULL;
        SubLevel host = RailSeams.serverHostOf(location);
        if (host != null) return railing(host);
        Pose3dc pose = RailSeams.serverPoseOf(location);
        return pose == null ? ScaleBounds.FULL : of(pose);
    }

    public static double railingAt(TrackGraphLocation location) {
        return location == null || location.edge == null ? ScaleBounds.FULL : railingAt(location.edge.getFirst());
    }

    public static boolean hostsFit(TrackNodeLocation a, TrackNodeLocation b) {
        return fits(railingAt(a), railingAt(b));
    }

    public static void enterCar(SubLevel car) {
        CARS.get().push(railing(car));
    }

    public static ServerSubLevel carBody(SableTrain.Car car) {
        if (car == null || car.subLevelId() == null) return null;
        SableTrain train = SableTrainRegistry.bySubLevel(car.subLevelId());
        if (train == null || train.level() == null) return null;
        ServerSubLevelContainer container = SubLevelContainer.getContainer(train.level());
        return container != null && container.getSubLevel(car.subLevelId()) instanceof ServerSubLevel body && !body.isRemoved()
                ? body : null;
    }

    public static void enterTrain(SableTrain train) {
        enterCar(train == null ? null : SableTrainDriver.axleSub(train));
    }

    public static void exitCar() {
        ArrayDeque<Double> cars = CARS.get();
        if (!cars.isEmpty()) cars.pop();
    }

    public static void beginSearch(Level level, BlockPos origin) {
        ArrayDeque<Double> cars = CARS.get();
        SEARCHES.get().push(cars.isEmpty() ? railingAt(level, origin) : cars.peek());
    }

    public static void endSearch() {
        ArrayDeque<Double> searches = SEARCHES.get();
        if (!searches.isEmpty()) searches.pop();
    }

    public static boolean searchAccepts(double track) {
        ArrayDeque<Double> searches = SEARCHES.get();
        return searches.isEmpty() || fits(searches.peek(), track);
    }

    public static BlockPos stageOrigin(double x, double y, double z, BlockPos block) {
        ORIGIN.set(new Vec3(x, y, z));
        return block;
    }

    public static Vec3 searchOrigin(BlockPos block) {
        Vec3 staged = ORIGIN.get();
        return staged != null && BlockPos.containing(staged.x, staged.y, staged.z).equals(block) ? staged : Vec3.atCenterOf(block);
    }

    public static void reset() {
        CARS.get().clear();
        SEARCHES.get().clear();
        ORIGIN.remove();
    }
}
