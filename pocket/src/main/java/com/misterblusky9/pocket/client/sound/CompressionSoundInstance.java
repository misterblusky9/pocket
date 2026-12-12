package com.misterblusky9.pocket.client.sound;

import com.misterblusky9.pym.api.client.ScaledSound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class CompressionSoundInstance extends AbstractTickableSoundInstance implements ScaledSound {
    private static final float CROWD_ATTACK = 0.5F;
    private static final float CROWD_RELEASE = 0.08F;
    private static final Map<String, Crowd> CROWDS = new HashMap<>();

    private final SoundAnchor anchor;
    private final Crowd crowd;
    private float level;
    private float target;
    private float step;
    private boolean fadingOut;
    private int ticksSeen;

    private CompressionSoundInstance(SoundEvent event, SoundAnchor anchor, float volume, float pitch,
                                     boolean looping, int fadeInTicks, String crowd) {
        super(event, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.anchor = anchor;
        this.crowd = CROWDS.computeIfAbsent(crowd == null ? event.getLocation().toString() : crowd, key -> new Crowd());
        this.looping = looping;
        this.delay = 0;
        this.pitch = pitch;
        this.target = volume;
        this.level = fadeInTicks > 0 ? 0.0F : volume;
        this.step = fadeInTicks > 0 ? volume / fadeInTicks : 0.0F;
        this.volume = this.level * this.crowd.gain;
        moveTo(anchor.position().get());
    }

    static CompressionSoundInstance play(SoundEvent event, SoundAnchor anchor, float volume, float pitch,
                                         boolean looping, int fadeInTicks) {
        return play(event, anchor, volume, pitch, looping, fadeInTicks, null);
    }

    static CompressionSoundInstance play(SoundEvent event, SoundAnchor anchor, float volume, float pitch,
                                         boolean looping, int fadeInTicks, String crowd) {
        CompressionSoundInstance sound = new CompressionSoundInstance(event, anchor, volume, pitch, looping, fadeInTicks, crowd);
        sound.crowd.members.add(sound);
        Minecraft.getInstance().getSoundManager().play(sound);
        return sound;
    }

    static void mix(Vec3 listener) {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        for (Crowd crowd : CROWDS.values()) crowd.mix(manager, listener);
    }

    static void forgetAll() {
        CROWDS.clear();
    }

    void setVolume(float volume, int ticks) {
        if (this.fadingOut) return;
        this.target = volume;
        this.step = Math.abs(volume - this.level) / Math.max(1, ticks);
    }

    void fadeOut(int ticks) {
        if (ticks <= 0) {
            stopNow();
            return;
        }
        this.fadingOut = true;
        this.target = 0.0F;
        this.step = Math.max(this.level, 1.0E-3F) / ticks;
    }

    @Override
    public double soundScale() {
        return this.anchor.scale().getAsDouble();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        Vec3 at = this.anchor.position().get();
        if (at == null) {
            stopNow();
            return;
        }
        moveTo(at);

        if (this.level < this.target) this.level = Math.min(this.target, this.level + this.step);
        else if (this.level > this.target) this.level = Math.max(this.target, this.level - this.step);
        this.volume = this.level * this.crowd.gain;

        if (this.fadingOut && this.level <= 0.0F) stopNow();
    }

    void stopNow() {
        this.crowd.members.remove(this);
        stop();
    }

    private void moveTo(Vec3 at) {
        if (at == null) return;
        this.x = at.x;
        this.y = at.y;
        this.z = at.z;
    }

    private float heard(Vec3 listener) {
        double range = 16.0D * Math.max(1.0F, this.level) * ScaledSound.reach(soundScale());
        double reach = 1.0D - Math.sqrt(this.distanceToSqr(listener)) / range;
        return reach <= 0.0D ? 0.0F : (float) (this.level * reach);
    }

    private double distanceToSqr(Vec3 listener) {
        double dx = this.x - listener.x;
        double dy = this.y - listener.y;
        double dz = this.z - listener.z;
        return dx * dx + dy * dy + dz * dz;
    }

    private static final class Crowd {
        private final List<CompressionSoundInstance> members = new ArrayList<>();
        private float gain = 1.0F;

        void mix(SoundManager manager, Vec3 listener) {
            members.removeIf(sound -> sound.isStopped() || !manager.isActive(sound) && sound.ticksSeen > 2);
            double power = 0.0D;
            for (CompressionSoundInstance sound : members) {
                sound.ticksSeen++;
                float heard = sound.heard(listener);
                power += heard * heard;
            }
            float wanted = power > 1.0D ? (float) (1.0D / Math.sqrt(power)) : 1.0F;
            float rate = wanted < this.gain ? CROWD_ATTACK : CROWD_RELEASE;
            this.gain += (wanted - this.gain) * rate;
        }
    }
}
