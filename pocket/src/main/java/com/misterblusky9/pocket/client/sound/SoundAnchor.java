package com.misterblusky9.pocket.client.sound;

import com.misterblusky9.pym.api.Pym;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

record SoundAnchor(Supplier<Vec3> position, DoubleSupplier scale) {
    static SoundAnchor on(Entity entity, Supplier<Vec3> position) {
        return new SoundAnchor(position, () -> Pym.entities().scaleOf(entity));
    }

    static SoundAnchor ownPitch(Supplier<Vec3> position) {
        return new SoundAnchor(position, () -> Double.NaN);
    }
}
