package com.misterblusky9.pym.internal.network;

import com.misterblusky9.pym.internal.PymMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.ResourceLocation;

public record ScaledParticlesPayload(double scale, ClientboundLevelParticlesPacket packet) implements CustomPacketPayload {
    public static final Type<ScaledParticlesPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PymMod.MOD_ID, "scaled_particles")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ScaledParticlesPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.DOUBLE, ScaledParticlesPayload::scale,
                    ClientboundLevelParticlesPacket.STREAM_CODEC, ScaledParticlesPayload::packet,
                    ScaledParticlesPayload::new
            );

    @Override
    public Type<ScaledParticlesPayload> type() {
        return TYPE;
    }
}
