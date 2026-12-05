package com.misterblusky9.pym.internal.entity;

import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.internal.network.ScaledParticlesPayload;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ScaledParticles {
    public static int send(
            ServerLevel level, double scale, ParticleOptions type,
            double x, double y, double z, int count,
            double dx, double dy, double dz, double speed
    ) {
        if (!ScaleBounds.isValid(scale) || ScaleBounds.same(scale, 1.0D)) {
            return level.sendParticles(type, x, y, z, count, dx, dy, dz, speed);
        }
        double spread = count == 0 ? 1.0D : scale;
        ScaledParticlesPayload payload = new ScaledParticlesPayload(scale, new ClientboundLevelParticlesPacket(
                type, false, x, y, z,
                (float) (dx * spread), (float) (dy * spread), (float) (dz * spread),
                (float) speed, count));
        Vec3 at = new Vec3(x, y, z);
        int sent = 0;
        for (ServerPlayer player : level.players()) {
            if (player.level() != level || !player.blockPosition().closerToCenterThan(at, 32.0D)) continue;
            PacketDistributor.sendToPlayer(player, payload);
            sent++;
        }
        return sent;
    }

    private ScaledParticles() {}
}
