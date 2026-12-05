package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.network.CompressionBeamPayload;
import com.misterblusky9.pocket.network.CompressionSyncPayload;

import java.util.UUID;

public final class CompressionClientHooks {
    private CompressionClientHooks() {}

    public static void acceptBeam(CompressionBeamPayload payload) {
        if (payload == null) return;
        CompressionBeamRenderer.setFiring(
                payload.playerId(), payload.firing(), payload.growing());
    }

    public static void accept(CompressionSyncPayload payload) {
        if (payload == null) return;

        if (payload.pulse()) {
            if (payload.sourcePlayerId() != null
                    && CompressionBeamRenderer.surge(payload.sourcePlayerId(), payload.subLevelId())) {
                return;
            }
            CompressionFieldRenderer.pulse(payload.subLevelId(), payload.sourcePlayerId());
            return;
        }

        if (payload.release()) {
            CompressionFieldRenderer.release(payload.subLevelId());

            CompressionBeamRenderer.clearTarget(payload.subLevelId());
            return;
        }

        UUID root = payload.rootId() == null ? payload.subLevelId() : payload.rootId();
        if (root.equals(payload.subLevelId())) CompressionBeamRenderer.setTarget(payload.sourcePlayerId(), root);
        CompressionFieldRenderer.begin(
                payload.subLevelId(), root, payload.hitLocalPos(), payload.acquireTicks(), payload.delay(),
                payload.growing(), payload.cellLimit(), !payload.beam());
    }
}
