package com.misterblusky9.pocket.compat.ragdolls;

import dev.leo.sableplayerragdoll.api.RagdollAPI;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.fml.ModList;

public final class Ragdolls {
    private static final String MOD_ID = "sable_player_ragdoll";
    private static final boolean INSTALLED = ModList.get().isLoaded(MOD_ID);

    public static boolean isPart(SubLevel subLevel) {
        if (!INSTALLED || subLevel == null || subLevel.isRemoved() || subLevel.getPlot() == null) return false;
        for (PlotChunkHolder holder : subLevel.getPlot().getLoadedChunks()) {
            LevelChunk chunk = holder.getChunk();
            if (chunk == null) continue;
            for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                ResourceLocation type = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType());
                if (type != null && MOD_ID.equals(type.getNamespace())) return true;
            }
        }
        return false;
    }

    public static boolean isRagdolled(ServerPlayer player) {
        return INSTALLED && player != null && Api.isRagdolled(player);
    }

    private static final class Api {
        static boolean isRagdolled(ServerPlayer player) {
            return RagdollAPI.isRagdolled(player);
        }
    }

    private Ragdolls() {}
}
