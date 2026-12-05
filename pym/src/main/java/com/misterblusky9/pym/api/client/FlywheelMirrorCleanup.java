package com.misterblusky9.pym.api.client;

import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.multiplayer.ClientLevel;

final class FlywheelMirrorCleanup {
    private FlywheelMirrorCleanup() {}

    static void remove(ClientLevel level, ClientSubLevel mirror) {
        VisualizationManager visuals = VisualizationManager.get(level);
        if (visuals != null) Mirrors.entities(mirror).forEach(visuals.entities()::queueRemove);
    }
}
