package com.misterblusky9.pym.api;

import com.misterblusky9.pym.internal.physics.InternalForceScaleContext;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

public final class InternalForces implements AutoCloseable {
    private final ServerSubLevel subLevel;

    private InternalForces(ServerSubLevel subLevel) {
        this.subLevel = subLevel;
    }

    public static InternalForces enter(ServerSubLevel subLevel) {
        InternalForceScaleContext.enter(subLevel);
        return new InternalForces(subLevel);
    }

    public static double massFactor(ServerSubLevel subLevel) {
        return InternalForceScaleContext.queuedFactors(subLevel)[0];
    }

    public static double scale(ServerSubLevel subLevel) {
        return InternalForceScaleContext.scaleOf(subLevel);
    }

    @Override
    public void close() {
        InternalForceScaleContext.exit(this.subLevel);
    }
}
