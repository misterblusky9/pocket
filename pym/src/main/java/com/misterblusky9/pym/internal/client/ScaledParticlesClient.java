package com.misterblusky9.pym.internal.client;

import com.misterblusky9.pym.internal.network.ScaledExplosionPayload;
import com.misterblusky9.pym.internal.network.ScaledParticlesPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

public final class ScaledParticlesClient {
    public static void accept(ScaledParticlesPayload payload) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;
        try (ParticleEmitterSource.Scope ignored = ParticleEmitterSource.push(payload.scale())) {
            connection.handleParticleEvent(payload.packet());
        }
    }

    public static void accept(ScaledExplosionPayload payload) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;
        try (ParticleEmitterSource.Scope ignored = ParticleEmitterSource.push(payload.scale())) {
            connection.handleExplosion(payload.packet());
        }
    }

    private ScaledParticlesClient() {}
}
