package com.misterblusky9.pocket.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public interface SubspaceCompressorPeripheral {
    boolean receivesBeam(BlockGetter level, BlockPos pos, BlockState state, Direction face);

    default @Nullable Direction lensFace(BlockState state, Vec3 local) {
        return null;
    }
}
