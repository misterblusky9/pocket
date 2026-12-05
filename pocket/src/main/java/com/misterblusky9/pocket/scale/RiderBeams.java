package com.misterblusky9.pocket.scale;

import com.misterblusky9.pocket.compression.MachineBeamDriver;
import com.misterblusky9.pym.api.ScaleDriver;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

final class RiderBeams {
    static boolean needsOwnBeam(Entity entity, ScaleDriver driver) {
        return driver instanceof MachineBeamDriver beam && !beam.carriesRiders()
                && entity instanceof LivingEntity && !(entity instanceof ArmorStand);
    }

    private RiderBeams() {}
}
