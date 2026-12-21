package com.misterblusky9.pocket.network;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ScaleTimerSyncPayload(boolean owned, int pausedTicks) implements CustomPacketPayload {
    public static final Type<ScaleTimerSyncPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "scale_timer_sync")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ScaleTimerSyncPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, packet) -> {
                        buf.writeBoolean(packet.owned());
                        buf.writeInt(packet.pausedTicks());
                    },
                    buf -> new ScaleTimerSyncPayload(buf.readBoolean(), buf.readInt())
            );

    @Override
    public Type<ScaleTimerSyncPayload> type() { return TYPE; }
}
