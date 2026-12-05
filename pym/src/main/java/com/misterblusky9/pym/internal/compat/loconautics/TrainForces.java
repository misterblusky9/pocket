package com.misterblusky9.pym.internal.compat.loconautics;

import com.misterblusky9.pym.internal.compat.loconautics.mixin.HandleBodyAccess;
import com.misterblusky9.pym.api.InternalForces;
import com.misterblusky9.pym.api.Pym;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class TrainForces {
    private TrainForces() {}

    public static void flush(RigidBodyHandle handle, Runnable apply) {
        ServerSubLevel sub = bodyOf(handle);
        if (sub == null) {
            apply.run();
            return;
        }
        try (InternalForces ignored = Pym.internalForces(sub)) {
            apply.run();
        }
    }

    public static void pointImpulse(RigidBodyHandle handle, Vector3dc plotPoint, Vector3dc localImpulse, Runnable apply) {
        ServerSubLevel sub = bodyOf(handle);
        if (sub == null) {
            apply.run();
            return;
        }
        double scale = InternalForces.scale(sub);
        Vector3dc center = sub.getMassTracker() == null ? null : sub.getMassTracker().getCenterOfMass();
        try (InternalForces ignored = Pym.internalForces(sub)) {
            if (scale == 1.0D || center == null) {
                apply.run();
                return;
            }
            Vector3d torque = new Vector3d(plotPoint).sub(center).cross(localImpulse).div(scale);
            handle.applyLinearAndAngularImpulse(localImpulse, torque, true);
        }
    }

    public static Vector3dc hostReaction(ServerSubLevel car, Vector3dc impulse) {
        if (car == null || impulse == null || car.isRemoved()) return impulse;
        double factor = InternalForces.massFactor(car);
        return factor == 1.0D ? impulse : new Vector3d(impulse).mul(factor);
    }

    private static ServerSubLevel bodyOf(RigidBodyHandle handle) {
        if (handle == null) return null;
        return ((HandleBodyAccess) handle).pym$body() instanceof ServerSubLevel sub && !sub.isRemoved() ? sub : null;
    }
}
