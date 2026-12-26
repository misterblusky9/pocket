package com.misterblusky9.pocket.compression;

import com.misterblusky9.pym.api.ScaleBounds;
import dev.simulated_team.simulated.content.blocks.lasers.LaserBehaviour;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

final class MergedFeed implements MachineBeamDriver.Host {
    private record Feeder(MachineBeamDriver.Host source, long seenAt) {}

    private final Map<Object, Feeder> feeders = new LinkedHashMap<>();
    private @Nullable MachineBeamDriver.Host lead;

    void see(Object who, MachineBeamDriver.Host source, long now) {
        this.feeders.put(who, new Feeder(source, now));
        if (this.lead == null) this.lead = source;
    }

    boolean leave(Object who) {
        this.feeders.remove(who);
        this.lead = null;
        return this.feeders.isEmpty();
    }

    void prune(long now) {
        Iterator<Feeder> it = this.feeders.values().iterator();
        while (it.hasNext()) {
            long seenAt = it.next().seenAt;
            if (seenAt != now && seenAt != now - 1) it.remove();
        }
        this.lead = null;
    }

    boolean isEmpty() {
        return this.feeders.isEmpty();
    }

    private @Nullable MachineBeamDriver.Host lead() {
        if (this.lead == null && !this.feeders.isEmpty()) this.lead = this.feeders.values().iterator().next().source;
        return this.lead;
    }

    static double middle(double low, double high, double meanLog2) {
        if (ScaleBounds.same(low, high)) return low;
        double down = Math.floor(meanLog2), up = Math.ceil(meanLog2);
        double below = meanLog2 - down, above = up - meanLog2;
        double rung = below < above ? down : above < below ? up : Math.abs(down) <= Math.abs(up) ? down : up;
        return Math.max(low, Math.min(high, Math.pow(2.0D, rung)));
    }

    @Override
    public double goalScale() {
        return blend(MachineBeamDriver.Host::goalScale);
    }

    @Override
    public double wantedScale() {
        return blend(MachineBeamDriver.Host::wantedScale);
    }

    private double blend(ToDoubleFunction<MachineBeamDriver.Host> scale) {
        if (this.feeders.size() == 1) return scale.applyAsDouble(this.feeders.values().iterator().next().source);
        double low = Double.MAX_VALUE, high = 0.0D, logs = 0.0D;
        int count = 0;
        for (Feeder feeder : this.feeders.values()) {
            double goal = scale.applyAsDouble(feeder.source);
            if (!ScaleBounds.isValid(goal)) continue;
            low = Math.min(low, goal);
            high = Math.max(high, goal);
            logs += Math.log(goal) / Math.log(2.0D);
            count++;
        }
        return count == 0 ? ScaleBounds.FULL : middle(low, high, logs / count);
    }

    @Override
    public boolean beamGrowing() {
        if (this.feeders.size() == 1) return this.feeders.values().iterator().next().source.beamGrowing();
        return wantedScale() > ScaleBounds.FULL;
    }

    @Override
    public ScaleBounds bounds() {
        return union(MachineBeamDriver.Host::bounds, ScaleBounds.SAFE);
    }

    @Override
    public ScaleBounds fuelled(ScaleBounds range) {
        return union(source -> source.fuelled(range), range);
    }

    private ScaleBounds union(Function<MachineBeamDriver.Host, ScaleBounds> each, ScaleBounds none) {
        double min = Double.MAX_VALUE, max = 0.0D;
        for (Feeder feeder : this.feeders.values()) {
            ScaleBounds bounds = each.apply(feeder.source);
            min = Math.min(min, bounds.min());
            max = Math.max(max, bounds.max());
        }
        return max == 0.0D ? none : new ScaleBounds(min, max);
    }

    @Override
    public boolean hostRemoved() {
        for (Feeder feeder : this.feeders.values()) {
            if (!feeder.source.hostRemoved()) return false;
        }
        return true;
    }

    @Override
    public boolean targetsContraptions() {
        MachineBeamDriver.Host lead = lead();
        return lead == null || lead.targetsContraptions();
    }

    @Override
    public boolean targetsEntities() {
        MachineBeamDriver.Host lead = lead();
        return lead == null || lead.targetsEntities();
    }

    @Override
    public @Nullable Level hostLevel() {
        MachineBeamDriver.Host lead = lead();
        return lead == null ? null : lead.hostLevel();
    }

    @Override
    public BlockPos hostPos() {
        MachineBeamDriver.Host lead = lead();
        return lead == null ? BlockPos.ZERO : lead.hostPos();
    }

    @Override
    public @Nullable LaserBehaviour laser() {
        return null;
    }

    @Override
    public Couple<Vec3> beam() {
        MachineBeamDriver.Host lead = lead();
        return lead == null ? Couple.create(Vec3.ZERO, Vec3.ZERO) : lead.beam();
    }

    @Override
    public float beamLength() {
        MachineBeamDriver.Host lead = lead();
        return lead == null ? 0.0F : lead.beamLength();
    }

    @Override
    public double transitionTicks() {
        MachineBeamDriver.Host lead = lead();
        return lead == null ? 1.0D : lead.transitionTicks();
    }

    @Override
    public BeamSession.Pace pace() {
        MachineBeamDriver.Host lead = lead();
        return lead == null ? BeamSession.Pace.COMPRESSOR_CORE : lead.pace();
    }

    @Override
    public int acquireSlowdown() {
        MachineBeamDriver.Host lead = lead();
        return lead == null ? 1 : lead.acquireSlowdown();
    }

    @Override
    public @Nullable UUID beamSource() {
        MachineBeamDriver.Host lead = lead();
        return lead == null ? null : lead.beamSource();
    }
}
