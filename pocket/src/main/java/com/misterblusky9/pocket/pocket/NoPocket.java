package com.misterblusky9.pocket.pocket;

import com.misterblusky9.pocket.PocketSized;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.Nullable;

public final class NoPocket {
    public static final TagKey<Block> TAG = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "nopocket"));

    public static boolean refuses(Player player, ServerSubLevel subLevel) {
        Block block = find(subLevel);
        if (block == null) return false;
        player.displayClientMessage(Component.translatable("pocket.message.cannot_pocket_block", block.getName()), true);
        return true;
    }

    public static @Nullable Block find(ServerSubLevel subLevel) {
        for (PlotChunkHolder holder : subLevel.getPlot().getLoadedChunks()) {
            for (LevelChunkSection section : holder.getChunk().getSections()) {
                if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(TAG))) continue;
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            BlockState state = section.getBlockState(x, y, z);
                            if (state.is(TAG)) return state.getBlock();
                        }
                    }
                }
            }
        }
        return null;
    }

    private NoPocket() {}
}
