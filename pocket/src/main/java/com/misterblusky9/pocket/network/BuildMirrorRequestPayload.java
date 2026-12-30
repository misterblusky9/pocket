package com.misterblusky9.pocket.network;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.build.BuildSites;
import com.misterblusky9.pocket.build.CarriedBuilds;
import com.misterblusky9.pocket.pocket.StoredSubLevelPacker;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

public record BuildMirrorRequestPayload(UUID token) implements CustomPacketPayload {
    public static final Type<BuildMirrorRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "build_mirror_request")
    );

    public static final StreamCodec<ByteBuf, BuildMirrorRequestPayload> STREAM_CODEC =
            UUIDUtil.STREAM_CODEC.map(BuildMirrorRequestPayload::new, BuildMirrorRequestPayload::token);

    public void handle(ServerPlayer player) {
        BuildMirrorPayload stored = StoredSubLevelPacker.mirror(player, token);
        if (stored != null) {
            PacketDistributor.sendToPlayer(player, stored);
            return;
        }
        BuildMirrorPayload carried = CarriedBuilds.mirror(token, player);
        if (carried != null) {
            PacketDistributor.sendToPlayer(player, carried);
            return;
        }
        PacketDistributor.sendToPlayer(player, BuildSites.storedMirror(player.serverLevel(), token));
    }

    @Override
    public Type<BuildMirrorRequestPayload> type() {
        return TYPE;
    }
}
