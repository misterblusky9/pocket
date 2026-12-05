package com.misterblusky9.pocket.compat.suityourself;

import com.misterblusky9.pocket.block.FacadeAlignment;
import com.misterblusky9.pocket.client.CopycatFacadeFrames;
import com.misterblusky9.pocket.client.FacadeSkin;
import com.misterblusky9.pocket.client.LostAndFoundScreen;
import com.misterblusky9.pocket.compat.simulated.CrossScaleWelds;
import com.misterblusky9.pocket.item.CaseSeal;
import com.misterblusky9.pocket.item.ModDataComponents;
import com.misterblusky9.suityourself.api.client.HatClientExtension;
import com.misterblusky9.suityourself.block.HatStandBlockEntity;
import com.misterblusky9.suityourself.block.ModBlocks;
import com.misterblusky9.suityourself.build.BuildHostBlockEntity;
import com.misterblusky9.suityourself.client.BuildMirrors;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class SuitYourselfClientCompat implements HatClientExtension {
    private static final Map<ClientSubLevel, Boolean> SHOWS = new WeakHashMap<>();

    public static void register() {
        HatClientExtension.register(new SuitYourselfClientCompat());
        CrossScaleWelds.setClientHatResolver(BuildMirrors::sameBuild);
        LostAndFoundScreen.invisibleHat = SuitYourselfClientCompat::invisible;
    }

    static boolean isHat(SubLevel subLevel) {
        return BuildMirrors.isKnownHatPart(subLevel);
    }

    static boolean onStand(SubLevel subLevel) {
        return BuildMirrors.isStandingHatPart(subLevel);
    }

    static @Nullable SubLevel mirror(@Nullable UUID token) {
        return BuildMirrors.peek(token);
    }

    @Override
    public void mirrored(UUID token, CompoundTag mirror) {
        if (mirror.contains(FacadeAlignment.MIRROR_KEY, Tag.TAG_INT_ARRAY))
            CopycatFacadeFrames.acceptAlignment(mirror.hasUUID("uuid") ? mirror.getUUID("uuid") : token,
                    mirror.getIntArray(FacadeAlignment.MIRROR_KEY));
    }

    @Override
    public void egg(HatStandBlockEntity.NameEgg egg, ClientSubLevel part) {
        if (egg == HatStandBlockEntity.NameEgg.MELONS) FacadeSkin.show(part);
    }

    @Override
    public @Nullable Component maker(ItemStack hat) {
        CaseSeal seal = hat.get(ModDataComponents.SEAL.get());
        return seal == null ? null : Component.translatable("pocket.tooltip.sealed_by", seal.ownerName())
                .withStyle(ChatFormatting.AQUA);
    }

    private static boolean invisible(ItemStack stack) {
        UUID token = BuildHostBlockEntity.token(stack);
        if (token == null || !stack.getOrDefault(com.misterblusky9.suityourself.item.ModDataComponents.CUSTOM_SPRITE.get(), true)
                || HatStandBlockEntity.headwearLayer(stack) != HatStandBlockEntity.LAYER_REMOVED) return false;
        ClientSubLevel mirror = BuildMirrors.get(stack);
        if (mirror == null) return true;
        if (shows(mirror)) return false;
        for (BuildMirrors.Rider rider : BuildMirrors.riders(token))
            if (shows(rider.mirror())) return false;
        return true;
    }

    private static boolean shows(ClientSubLevel mirror) {
        return SHOWS.computeIfAbsent(mirror, SuitYourselfClientCompat::scan);
    }

    private static boolean scan(ClientSubLevel mirror) {
        for (PlotChunkHolder holder : mirror.getPlot().getLoadedChunks()) {
            for (LevelChunkSection section : holder.getChunk().getSections()) {
                if (section.hasOnlyAir()) continue;
                for (int y = 0; y < 16; y++)
                    for (int x = 0; x < 16; x++)
                        for (int z = 0; z < 16; z++) {
                            BlockState state = section.getBlockState(x, y, z);
                            if (!state.isAir() && !state.is(ModBlocks.HAT_DUMMY.get())) return true;
                        }
            }
        }
        return false;
    }

    private SuitYourselfClientCompat() {}
}
