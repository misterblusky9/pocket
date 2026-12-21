package com.misterblusky9.pocket.network;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ShrinkrayControlsSelectPayload(BlockPos pos, double scale, int targetingMode) implements CustomPacketPayload {
    public static final Type<ShrinkrayControlsSelectPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "shrinkray_controls_select"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ShrinkrayControlsSelectPayload> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeBlockPos(packet.pos());
                buf.writeDouble(packet.scale());
                buf.writeVarInt(packet.targetingMode());
            },
            buf -> new ShrinkrayControlsSelectPayload(buf.readBlockPos(), buf.readDouble(), buf.readVarInt()));

    @Override
    public Type<ShrinkrayControlsSelectPayload> type() { return TYPE; }
}
