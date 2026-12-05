package com.misterblusky9.pocket.compression;

import com.misterblusky9.pocket.block.SubspaceCompressorPeripheral;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class LensPick {
    private LensPick() {}

    public static @Nullable BlockHitResult pick(Level level, @Nullable BlockHitResult hit) {
        if (hit == null || hit.getType() == HitResult.Type.MISS) return null;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SubspaceCompressorPeripheral peripheral)) return null;
        Direction lens = peripheral.lensFace(state, hit.getLocation().subtract(Vec3.atLowerCornerOf(pos)));
        Direction face = lens != null ? lens : hit.getDirection();
        if (!peripheral.receivesBeam(level, pos, state, face)) return null;
        return face == hit.getDirection() ? hit : new BlockHitResult(hit.getLocation(), face, pos, hit.isInside());
    }
}
