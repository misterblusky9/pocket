package com.misterblusky9.pocket.ponder;

import net.createmod.ponder.api.scene.SceneBuilder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class Timeline {
    private record Step(int tick, int order, Runnable action) {}

    private final SceneBuilder scene;
    private final List<Step> steps = new ArrayList<>();

    Timeline(SceneBuilder scene) {
        this.scene = scene;
    }

    Timeline at(int tick, Runnable action) {
        this.steps.add(new Step(tick, this.steps.size(), action));
        return this;
    }

    void play(int end) {
        this.steps.sort(Comparator.comparingInt(Step::tick).thenComparingInt(Step::order));
        int now = 0;
        for (Step step : this.steps) {
            if (step.tick() > now) {
                this.scene.idle(step.tick() - now);
                now = step.tick();
            }
            step.action().run();
        }
        if (end > now) this.scene.idle(end - now);
    }
}
