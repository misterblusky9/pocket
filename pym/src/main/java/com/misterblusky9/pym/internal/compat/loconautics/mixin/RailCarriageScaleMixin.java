package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lycoris.loconautics.trainphysics.rail.RailCarriage;
import com.misterblusky9.pym.internal.compat.loconautics.LoconauticsRailAccess;
import com.misterblusky9.pym.internal.compat.loconautics.TrainScale;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackGraph;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RailCarriage.class, remap = false)
public abstract class RailCarriageScaleMixin implements LoconauticsRailAccess {
    @Shadow(remap = false) @Final private TravellingPoint leading;
    @Shadow(remap = false) @Final private TravellingPoint trailing;

    @Shadow(remap = false)
    private static ServerSubLevel hostOf(TravellingPoint point) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    private static Pose3dc poseOf(TravellingPoint point) {
        throw new AssertionError();
    }

    @Override
    public double pym$leadingScale() {
        return TrainScale.of(poseOf(this.leading));
    }

    @Override
    public double pym$trailingScale() {
        return TrainScale.of(poseOf(this.trailing));
    }

    @Override
    public ServerSubLevel pym$leadingHost() {
        return hostOf(this.leading);
    }

    @Override
    public ServerSubLevel pym$trailingHost() {
        return hostOf(this.trailing);
    }

    @Override
    public boolean pym$hasBothEdges() {
        return this.leading != null && this.leading.edge != null && this.trailing != null && this.trailing.edge != null;
    }

    @ModifyExpressionValue(
            method = {"tick", "clampStress"},
            at = @At(value = "FIELD", target = "Lcom/lycoris/loconautics/trainphysics/rail/RailCarriage;bogeySpacing:D"),
            remap = false)
    private double pym$physicalSpacing(double spacing) {
        return spacing * TrainScale.of(poseOf(this.leading));
    }

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/entity/TravellingPoint;travel(Lcom/simibubi/create/content/trains/graph/TrackGraph;DLcom/simibubi/create/content/trains/entity/TravellingPoint$ITrackSelector;Lcom/simibubi/create/content/trains/entity/TravellingPoint$IEdgePointListener;Lcom/simibubi/create/content/trains/entity/TravellingPoint$ITurnListener;Lcom/simibubi/create/content/trains/entity/TravellingPoint$IPortalListener;)D"),
            remap = false)
    private double pym$travelMetric(TravellingPoint point, TrackGraph graph, double distance,
                                    TravellingPoint.ITrackSelector selector, TravellingPoint.IEdgePointListener edges,
                                    TravellingPoint.ITurnListener turns, TravellingPoint.IPortalListener portals,
                                    Operation<Double> original) {
        double scale = TrainScale.of(poseOf(point));
        return original.call(point, graph, distance / scale, selector, edges, turns, portals) * scale;
    }
}
