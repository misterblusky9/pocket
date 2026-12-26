package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.block.SubspaceCompressorCoreBlockEntity;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

final class SubspaceCompressorCoreGear {
    private static final Map<SubspaceCompressorCoreBlockEntity, CompressionCogSpin> SPINS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SubspaceCompressorCoreBlockEntity, CompressionCogSpin> SWEEPS = new WeakHashMap<>();

    static final CompressionGunSweep.Geometry SWEEP = new CompressionGunSweep.Geometry(
            geometry("block"), geometry("gear"), 1.0F);

    private SubspaceCompressorCoreGear() {}

    private static ResourceLocation geometry(String name) {
        return ResourceLocation.fromNamespaceAndPath(
                PocketSized.MOD_ID, "models/block/subspace_compressor_core/" + name + ".json");
    }

    static CompressionCogSpin spin(SubspaceCompressorCoreBlockEntity be, float partialTicks) {
        CompressionCogSpin spin = SPINS.computeIfAbsent(be, ignored -> new CompressionCogSpin());
        boolean positiveFacing = be.facing().getAxisDirection() == Direction.AxisDirection.POSITIVE;
        boolean positiveSpin = be.mode().isGrowing() != positiveFacing;
        float progress = be.spoolProgress(partialTicks);
        float now = AnimationTickHolder.getRenderTime(be.getLevel());
        synchronized (spin) {
            spin.turn(spin.frame(now), be.isSpooling(), be.isTurning(), positiveSpin, progress);
        }
        return spin;
    }

    static CompressionCogSpin sweep(SubspaceCompressorCoreBlockEntity be, float partialTicks) {
        CompressionCogSpin sweep = SWEEPS.computeIfAbsent(be, ignored -> new CompressionCogSpin());
        float delta = sweep.frame(AnimationTickHolder.getRenderTime(be.getLevel()));
        boolean spooling = be.isSpooling();
        float progress = be.spoolProgress(partialTicks);
        if (spooling) sweep.growing = be.beamGrowing();
        sweep.source = CompressionGunSweep.advanceSource(SWEEP, sweep.source, spooling, progress, delta);
        sweep.sweep = CompressionGunSweep.advance(
                SWEEP, SubspaceCompressorCoreRenderer.GEAR.get(), sweep.sweep, spooling, progress, delta);
        return sweep;
    }

    static Quaternionf facing(Direction facing) {
        return new Quaternionf().rotateTo(0, 0, -1, facing.getStepX(), facing.getStepY(), facing.getStepZ());
    }
}
