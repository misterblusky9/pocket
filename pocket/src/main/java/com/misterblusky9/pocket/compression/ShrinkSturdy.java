package com.misterblusky9.pocket.compression;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class ShrinkSturdy {
    public static final TagKey<Block> TAG = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "shrink_sturdy"));

    private ShrinkSturdy() {}

    public static boolean is(@Nullable BlockState state) {
        return state != null && state.is(TAG);
    }

    public static boolean at(BlockGetter level, @Nullable BlockPos pos) {
        return pos != null && is(level.getBlockState(pos));
    }
}
