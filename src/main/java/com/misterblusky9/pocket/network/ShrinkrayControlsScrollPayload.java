package com.misterblusky9.pocket.network;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ShrinkrayControlsScrollPayload(BlockPos pos, int steps) implements CustomPacketPayload {
    public static final Type<ShrinkrayControlsScrollPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "shrinkray_controls_scroll"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ShrinkrayControlsScrollPayload> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeBlockPos(packet.pos());
                buf.writeVarInt(packet.steps());
            },
            buf -> new ShrinkrayControlsScrollPayload(buf.readBlockPos(), buf.readVarInt()));

    @Override
    public Type<ShrinkrayControlsScrollPayload> type() { return TYPE; }
}
