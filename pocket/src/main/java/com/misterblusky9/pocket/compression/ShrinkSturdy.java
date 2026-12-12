package com.misterblusky9.pocket.compression;

import com.misterblusky9.pocket.PocketSized;
import com.simibubi.create.content.decoration.copycat.CopycatBlockEntity;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class ShrinkSturdy {
    public static final TagKey<Block> TAG = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "shrink_sturdy"));

    private static final @Nullable Class<?> COPYCATS_PLUS_BE;
    private static final @Nullable MethodHandle COPYCATS_PLUS_MATERIAL;

    static {
        Class<?> type = null;
        MethodHandle material = null;
        try {
            type = Class.forName("com.copycatsplus.copycats.foundation.copycat.ICopycatBlockEntity");
            material = MethodHandles.publicLookup().findVirtual(type, "getMaterial",
                    MethodType.methodType(BlockState.class));
        } catch (ReflectiveOperationException | LinkageError ignored) {
            type = null;
            material = null;
        }
        COPYCATS_PLUS_BE = type;
        COPYCATS_PLUS_MATERIAL = material;
    }

    private ShrinkSturdy() {}

    public static boolean is(@Nullable BlockState state) {
        return state != null && state.is(TAG);
    }

    public static boolean at(BlockGetter level, @Nullable BlockPos pos) {
        return pos != null && is(level, pos, level.getBlockState(pos));
    }

    public static boolean is(BlockGetter level, BlockPos pos, BlockState state) {
        if (is(state)) return true;
        if (!state.hasBlockEntity()) return false;
        return is(copycatMaterial(level.getBlockEntity(pos)));
    }

    private static @Nullable BlockState copycatMaterial(@Nullable BlockEntity blockEntity) {
        if (blockEntity instanceof CopycatBlockEntity copycat) return copycat.getMaterial();
        if (COPYCATS_PLUS_MATERIAL != null && COPYCATS_PLUS_BE.isInstance(blockEntity)) {
            try {
                return (BlockState) COPYCATS_PLUS_MATERIAL.invoke(blockEntity);
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }
}
