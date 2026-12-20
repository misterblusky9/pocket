package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.compression.EntityCompressionTargeting;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

interface CompressionBeamOwner {
    Vec3 muzzle(float partialTick);

    Vec3 aimOrigin();

    Vec3 aimDirection();

    double range();

    double scale();

    default double gravity() { return 0.0D; }

    default float beamWidth() { return 1.0F; }

    @Nullable Entity emitter();

    @Nullable EntityCompressionTargeting.Target entityTarget(double range);

    default void chargedUp() {}

    default boolean precharged() { return false; }

    default @Nullable ClientSubLevel hostSubLevel() { return null; }

    default MuzzleFlash.@Nullable Placement flash(float partialTick) { return null; }

    default BlockHitResult clip(Level level, Vec3 from, Vec3 to) {
        Entity emitter = emitter();
        return level.clip(emitter == null
                ? new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())
                : new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, emitter));
    }
}
