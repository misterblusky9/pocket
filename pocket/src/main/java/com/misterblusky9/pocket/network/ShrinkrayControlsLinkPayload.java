package com.misterblusky9.pocket.network;

import com.misterblusky9.pocket.PocketSized;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record ShrinkrayControlsLinkPayload(BlockPos pos, List<BlockPos> targets) implements CustomPacketPayload {
    public static final Type<ShrinkrayControlsLinkPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "shrinkray_controls_link"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ShrinkrayControlsLinkPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ShrinkrayControlsLinkPayload::pos,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(64)), ShrinkrayControlsLinkPayload::targets,
            ShrinkrayControlsLinkPayload::new);

    @Override
    public Type<ShrinkrayControlsLinkPayload> type() { return TYPE; }
}
