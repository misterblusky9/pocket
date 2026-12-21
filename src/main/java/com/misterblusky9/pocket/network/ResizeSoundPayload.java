package com.misterblusky9.pocket.network;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

public record ResizeSoundPayload(int actorId, boolean growing, double stepFrom, double stepTo) implements CustomPacketPayload {
    public static final Type<ResizeSoundPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "resize_sound")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ResizeSoundPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ResizeSoundPayload::actorId,
            ByteBufCodecs.BOOL, ResizeSoundPayload::growing,
            ByteBufCodecs.DOUBLE, ResizeSoundPayload::stepFrom,
            ByteBufCodecs.DOUBLE, ResizeSoundPayload::stepTo,
            ResizeSoundPayload::new
    );

    private static final double RANGE = 48.0D;

    @Override
    public Type<ResizeSoundPayload> type() { return TYPE; }

    public static void send(ServerPlayer actor, Entity target, double stepFrom, double stepTo) {
        if (actor == null || actor.isRemoved() || actor == target) return;
        PacketDistributor.sendToPlayersNear(actor.serverLevel(), null, actor.getX(), actor.getY(), actor.getZ(), RANGE,
                new ResizeSoundPayload(actor.getId(), stepTo > stepFrom, stepFrom, stepTo));
    }
}
