package com.misterblusky9.pocket.network;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

public record ScaleRefusalPayload(UUID subLevel) implements CustomPacketPayload {
    public static final Type<ScaleRefusalPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "scale_refusal")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ScaleRefusalPayload> STREAM_CODEC =
            StreamCodec.composite(UUIDUtil.STREAM_CODEC, ScaleRefusalPayload::subLevel, ScaleRefusalPayload::new);

    @Override
    public Type<ScaleRefusalPayload> type() { return TYPE; }

    public static void send(ServerPlayer player, UUID subLevel) {
        if (player == null || subLevel == null) return;
        PacketDistributor.sendToPlayer(player, new ScaleRefusalPayload(subLevel));
    }
}
