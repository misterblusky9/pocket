package com.misterblusky9.pocket.client.sound;

import com.misterblusky9.pocket.client.ShrinkRayHoverOutline;
import com.misterblusky9.pocket.sound.ModSounds;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pym.api.client.ScaledSound;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3dc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class ResizeSounds {
    static final int SIREN_TICKS = 16;
    static final float SIREN_VOLUME = 0.8F;
    static final float SIREN_PITCH = 0.75F;

    private static final double HEARING_RANGE = 48.0D;
    private static final double SAME_SIREN_RANGE = 8.0D;
    private static final int GLOW_TAIL_TICKS = 4;

    private static final Map<UUID, Double> SUBLEVEL_TARGETS = new HashMap<>();
    private static final Map<Integer, Double> ENTITY_TARGETS = new HashMap<>();
    private static final List<Siren> SIRENS = new ArrayList<>();
    private static final List<Started> STARTED = new ArrayList<>();
    private static ClientLevel watched;

    private record Started(Vec3 at, boolean growing) {}

    private ResizeSounds() {}

    static void tick(ClientLevel level, Vec3 listener) {
        if (level != watched) {
            clear();
            watched = level;
        }
        STARTED.clear();
        watchSubLevels(level, listener);
        watchEntities(level, listener);
        SIRENS.removeIf(Siren::tick);
    }

    static void clear() {
        SIRENS.forEach(Siren::stopNow);
        SIRENS.clear();
        SUBLEVEL_TARGETS.clear();
        ENTITY_TARGETS.clear();
        STARTED.clear();
        watched = null;
    }

    public static void actor(int entityId, boolean growing, double from, double to) {
        ClientLevel level = watched;
        Entity actor = level == null ? null : level.getEntity(entityId);
        if (actor != null) SIRENS.add(Siren.start(growing, from, to, around(actor)));
    }

    static double listenerScale() {
        Entity listener = Minecraft.getInstance().getCameraEntity();
        double scale = listener == null ? ScaleBounds.FULL : Pym.entities().scaleOf(listener);
        return ScaleBounds.isValid(scale) ? scale : ScaleBounds.FULL;
    }

    static float sirenPitch(double from, double to, double listener) {
        if (!(from > 0.0D) || !(to > 0.0D) || Double.isInfinite(from) || Double.isInfinite(to)) return SIREN_PITCH;
        double pitch = SIREN_PITCH * ScaledSound.pitch(listener, Math.sqrt(from) * Math.sqrt(to));
        return (float) Mth.clamp(pitch, 0.5D, 2.0D);
    }

    static Supplier<Vec3> around(Entity entity) {
        return () -> entity.isRemoved() ? null : entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
    }

    private static void watchSubLevels(ClientLevel level, Vec3 listener) {
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            SUBLEVEL_TARGETS.clear();
            return;
        }
        Set<UUID> present = new HashSet<>();
        for (SubLevel raw : container.getAllSubLevels()) {
            if (!(raw instanceof ClientSubLevel subLevel) || subLevel.isRemoved()) continue;
            UUID id = subLevel.getUniqueId();
            if (id == null) continue;
            present.add(id);

            double target = Pym.scale().settled(subLevel);
            Double before = SUBLEVEL_TARGETS.put(id, target);
            if (before == null || ScaleBounds.same(before, target) || Pym.scale().isSettled(subLevel)) continue;
            if (CompressionGunSounds.voices(id)) continue;

            Supplier<Vec3> at = () -> subLevel.isRemoved() ? null : centre(subLevel);
            begin(before, target, at, listener);
        }
        SUBLEVEL_TARGETS.keySet().retainAll(present);
    }

    private static void watchEntities(ClientLevel level, Vec3 listener) {
        Set<Integer> present = new HashSet<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity.isRemoved() || !Pym.entities().supports(entity)) continue;
            int id = entity.getId();
            present.add(id);

            double target = Pym.entities().target(entity);
            double scale = Pym.entities().scaleOf(entity);
            boolean ramping = !ScaleBounds.same(scale, target);
            if (ramping) ShrinkRayHoverOutline.holdCompressionGlow(entity.getUUID(), target > scale, GLOW_TAIL_TICKS);

            Double before = ENTITY_TARGETS.put(id, target);
            if (before == null || ScaleBounds.same(before, target) || !ramping) continue;

            ShrinkRayHoverOutline.holdCompressionGlow(entity.getUUID(), target > before, SIREN_TICKS);
            begin(before, target, around(entity), listener);
        }
        ENTITY_TARGETS.keySet().retainAll(present);
    }

    private static void begin(double from, double to, Supplier<Vec3> at, Vec3 listener) {
        boolean growing = to > from;
        Vec3 where = at.get();
        if (where == null || where.distanceTo(listener) > HEARING_RANGE) return;
        for (Started started : STARTED) {
            if (started.growing() == growing && started.at().distanceTo(where) < SAME_SIREN_RANGE) return;
        }
        STARTED.add(new Started(where, growing));
        SIRENS.add(Siren.start(growing, from, to, at));
    }

    private static Vec3 centre(ClientSubLevel subLevel) {
        Vector3dc position = subLevel.renderPose().position();
        return new Vec3(position.x(), position.y(), position.z());
    }

    static final class Siren {
        private final CompressionSoundInstance sound;
        private int age;
        private boolean fading;

        private Siren(CompressionSoundInstance sound) {
            this.sound = sound;
        }

        static Siren start(boolean growing, double from, double to, Supplier<Vec3> at) {
            return new Siren(CompressionSoundInstance.play(
                    growing ? ModSounds.RESIZE_GROW.get() : ModSounds.RESIZE_SHRINK.get(),
                    SoundAnchor.ownPitch(at), SIREN_VOLUME, sirenPitch(from, to, listenerScale()), true, 3, "pocket:resize"));
        }

        boolean tick() {
            this.age++;
            if (!this.fading && this.age >= SIREN_TICKS) fade(3);
            return this.fading;
        }

        void fade(int ticks) {
            this.fading = true;
            this.sound.fadeOut(ticks);
        }

        void stopNow() {
            this.sound.stopNow();
        }
    }
}
