package com.misterblusky9.pym.internal.network;

import com.misterblusky9.pym.internal.PymMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.resources.ResourceLocation;

public record ScaledExplosionPayload(double scale, ClientboundExplodePacket packet) implements CustomPacketPayload {
    public static final Type<ScaledExplosionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PymMod.MOD_ID, "scaled_explosion")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ScaledExplosionPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.DOUBLE, ScaledExplosionPayload::scale,
                    ClientboundExplodePacket.STREAM_CODEC, ScaledExplosionPayload::packet,
                    ScaledExplosionPayload::new
            );

    @Override
    public Type<ScaledExplosionPayload> type() {
        return TYPE;
    }
}
