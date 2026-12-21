package com.misterblusky9.pocket.network;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.compression.CompressionGroup;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

public record CompressionSyncPayload(
        UUID subLevelId,
        UUID sourcePlayerId,
        BlockPos hitLocalPos,
        int acquireTicks,
        boolean beam,
        boolean release,
        boolean pulse,
        boolean growing,
        int cellLimit,
        UUID rootId,
        int delay,
        double stepFrom,
        double stepTo
) implements CustomPacketPayload {
    public static final Type<CompressionSyncPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "compression_sync")
    );

    private static final UUID NO_SOURCE = new UUID(0L, 0L);

    public static final StreamCodec<RegistryFriendlyByteBuf, CompressionSyncPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, packet) -> {
                        buf.writeUUID(packet.subLevelId());
                        buf.writeUUID(packet.sourcePlayerId() == null ? NO_SOURCE : packet.sourcePlayerId());
                        buf.writeBlockPos(packet.hitLocalPos());
                        buf.writeVarInt(packet.acquireTicks());
                        buf.writeBoolean(packet.beam());
                        buf.writeBoolean(packet.release());
                        buf.writeBoolean(packet.pulse());
                        buf.writeBoolean(packet.growing());
                        buf.writeVarInt(packet.cellLimit());
                        buf.writeUUID(packet.rootId() == null ? packet.subLevelId() : packet.rootId());
                        buf.writeVarInt(packet.delay());
                        buf.writeDouble(packet.stepFrom());
                        buf.writeDouble(packet.stepTo());
                    },
                    buf -> {
                        UUID subLevelId = buf.readUUID();
                        UUID source = buf.readUUID();
                        return new CompressionSyncPayload(
                                subLevelId,
                                NO_SOURCE.equals(source) ? null : source,
                                buf.readBlockPos(),
                                buf.readVarInt(),
                                buf.readBoolean(),
                                buf.readBoolean(),
                                buf.readBoolean(),
                                buf.readBoolean(),
                                buf.readVarInt(),
                                buf.readUUID(),
                                buf.readVarInt(),
                                buf.readDouble(),
                                buf.readDouble()
                        );
                    }
            );

    @Override
    public Type<CompressionSyncPayload> type() { return TYPE; }

    public static void sendBegin(
            CompressionGroup group,
            ServerPlayer source,
            int acquireTicks,
            boolean beam,
            boolean growing,
            int cellLimit
    ) {
        sendBegin(group, source == null ? null : source.getUUID(), acquireTicks, beam, growing, cellLimit);
    }

    public static void sendMachineBegin(CompressionGroup group, int acquireTicks, boolean growing) {
        sendBegin(group, (UUID) null, acquireTicks, true, growing, 0);
    }

    public static void sendSourcedBegin(CompressionGroup group, UUID sourceId, int acquireTicks, boolean growing) {
        sendBegin(group, sourceId, acquireTicks, true, growing, 0);
    }

    private static void sendBegin(
            CompressionGroup group,
            UUID sourceId,
            int acquireTicks,
            boolean beam,
            boolean growing,
            int cellLimit
    ) {
        if (group == null || group.rootId() == null) return;
        if (!(group.root().getLevel() instanceof ServerLevel level)) return;

        UUID root = group.rootId();
        for (CompressionGroup.Member member : group.members()) {
            UUID id = member.subLevel().getUniqueId();
            if (id == null) continue;
            int delay = Math.min(Math.max(0, acquireTicks - 1), Math.round(member.lead() * acquireTicks));
            PacketDistributor.sendToPlayersInDimension(level, new CompressionSyncPayload(
                    id,
                    sourceId,
                    member.seed(),
                    acquireTicks,
                    beam,
                    false,
                    false,
                    growing,
                    cellLimit,
                    root,
                    delay,
                    Double.NaN,
                    Double.NaN
            ));
        }
    }

    public static void sendPulse(ServerSubLevel subLevel, UUID holder, double stepFrom, double stepTo) {
        if (subLevel == null || subLevel.getUniqueId() == null) return;
        if (!(subLevel.getLevel() instanceof ServerLevel level)) return;
        PacketDistributor.sendToPlayersInDimension(level, new CompressionSyncPayload(
                subLevel.getUniqueId(), holder, BlockPos.ZERO, 0, false, false, true, false, 0, null, 0, stepFrom, stepTo
        ));
    }

    public static void sendRelease(ServerSubLevel subLevel) {
        if (subLevel == null || subLevel.getUniqueId() == null) return;
        if (!(subLevel.getLevel() instanceof ServerLevel level)) return;
        sendRelease(level, subLevel.getUniqueId());
    }

    public static void sendRelease(ServerLevel level, UUID subLevelId) {
        if (level == null || subLevelId == null) return;
        PacketDistributor.sendToPlayersInDimension(level, new CompressionSyncPayload(
                subLevelId, null, BlockPos.ZERO, 0, false, true, false, false, 0, null, 0, Double.NaN, Double.NaN
        ));
    }
}
