package com.misterblusky9.pocket.client;

import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public final class WarpedOilTint {
    private static final SimplexNoise NOISE = new SimplexNoise(new LegacyRandomSource(7301L));
    private static final double SPREAD = 18.0D;
    private static final double STRENGTH = 0.08D;

    private WarpedOilTint() {}

    public static int at(BlockPos pos) {
        double shift = NOISE.getValue(pos.getX() / SPREAD, pos.getY() / SPREAD, pos.getZ() / SPREAD) * STRENGTH;
        int green = (int) Math.round(255.0D * (1.0D - Math.max(0.0D, shift)));
        int blue = (int) Math.round(255.0D * (1.0D - Math.max(0.0D, -shift)));
        return FastColor.ARGB32.color(255, 255, green, blue);
    }
}
