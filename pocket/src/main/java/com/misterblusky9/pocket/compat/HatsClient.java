package com.misterblusky9.pocket.compat;

import com.misterblusky9.pocket.block.FacadeAlignment;
import com.misterblusky9.pocket.client.CopycatFacadeFrames;
import com.misterblusky9.pocket.client.FacadeSkin;
import com.misterblusky9.pocket.compat.simulated.CrossScaleWelds;
import com.misterblusky9.pocket.item.CaseSeal;
import com.misterblusky9.pocket.item.ModDataComponents;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.UnaryOperator;

public final class HatsClient {
    private static UnaryOperator<HitResult> aim = UnaryOperator.identity();

    public static void sameHat(BiPredicate<SubLevel, SubLevel> resolver) {
        CrossScaleWelds.setClientHatResolver(resolver);
    }

    public static void aimThrough(UnaryOperator<HitResult> resolver) {
        aim = resolver;
    }

    public static @Nullable HitResult aim(@Nullable HitResult hit) {
        return hit == null ? null : aim.apply(hit);
    }

    public static boolean offStand(@Nullable SubLevel subLevel) {
        return Hats.isHat(subLevel) && !Hats.get().onStand(subLevel);
    }

    public static void mirrored(UUID token, CompoundTag mirror) {
        if (mirror.contains(FacadeAlignment.MIRROR_KEY, Tag.TAG_INT_ARRAY))
            CopycatFacadeFrames.acceptAlignment(mirror.hasUUID("uuid") ? mirror.getUUID("uuid") : token,
                    mirror.getIntArray(FacadeAlignment.MIRROR_KEY));
    }

    public static void showFacadeSkin(ClientSubLevel part) {
        FacadeSkin.show(part);
    }

    public static @Nullable Component sealedBy(ItemStack hat) {
        CaseSeal seal = hat.get(ModDataComponents.SEAL.get());
        return seal == null ? null : Component.translatable("pocket.tooltip.sealed_by", seal.ownerName())
                .withStyle(ChatFormatting.AQUA);
    }

    private HatsClient() {}
}
