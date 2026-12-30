package com.misterblusky9.pocket.pocket;

import com.misterblusky9.pocket.block.FacadeAlignment;
import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pocket.network.BuildMirrorPayload;
import com.misterblusky9.pym.api.LostAndFound;
import com.misterblusky9.pym.api.Plots;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class StoredSubLevelPacker implements LostAndFound.Packer {
    @Override
    public ItemStack icon(ServerLevel level, UUID subLevel, CompoundTag saved, double scale) {
        return PocketCaseItem.bare(level, subLevel, saved.getString("display_name"), scale);
    }

    @Override
    public @Nullable ItemStack pack(ServerPlayer player, ServerSubLevel subLevel) {
        return PocketedSubLevelEvents.pack(player, subLevel);
    }

    public static @Nullable BuildMirrorPayload mirror(ServerPlayer viewer, UUID subLevel) {
        LostAndFound.Stored stored = LostAndFound.stored(viewer, subLevel);
        if (stored == null) return null;
        CompoundTag plot = stored.saved().getCompound("plot");
        CompoundTag children = new CompoundTag();
        FacadeAlignment.stamp(children, stored.saved().getCompound("user_data"));
        return new BuildMirrorPayload(subLevel, Plots.view(subLevel, plot, stored.level(), viewer.serverLevel())
                ? plot : new CompoundTag(), children);
    }
}
