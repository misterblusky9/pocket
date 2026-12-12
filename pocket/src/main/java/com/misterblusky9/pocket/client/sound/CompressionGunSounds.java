package com.misterblusky9.pocket.client.sound;

import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlock;
import com.misterblusky9.pocket.block.MountedCompressionCannonBaseBlockEntity;
import com.misterblusky9.pocket.block.SubspaceCompressorCoreBlockEntity;
import com.misterblusky9.pocket.client.CompressionBeamRenderer;
import com.misterblusky9.pocket.client.CompressionFieldRenderer;
import com.misterblusky9.pocket.compression.BeamSession;
import com.misterblusky9.pocket.item.CompressionGunItem;
import com.misterblusky9.pocket.item.CompressionGunTank;
import com.misterblusky9.pocket.sound.ModSounds;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class CompressionGunSounds {
    static final int FWOOMP_LEAD_TICKS = 5;

    private static final double HEARING_RANGE = 48.0D;
    private static final float STAFF_PITCH = 0.8F;
    private static final float IDLE_PITCH = 1.0F;
    private static final float ACQUIRE_PITCH = 0.8F;
    private static final float HUM_VOLUME = 0.75F;
    private static final RandomSource RANDOM = RandomSource.create();

    private static final SoundEvent FWOOMP = external("create", "fwoomp");
    private static final SoundEvent STEAM = external("create", "steam");
    private static final SoundEvent STAFF_IGNITE = external("simulated", "item.physics_staff.ignite");
    private static final SoundEvent STAFF_IDLE = external("simulated", "item.physics_staff.idle");
    private static final SoundEvent STAFF_EXTINGUISH = external("simulated", "item.physics_staff.extinguish");

    private static final Map<UUID, Spool> GUNS = new HashMap<>();
    private static final Map<SubspaceCompressorCoreBlockEntity, Spool> CORES = new IdentityHashMap<>();
    private static final Map<MountedCompressionCannonBaseBlockEntity, Cannon> CANNONS = new IdentityHashMap<>();
    private static final Map<UUID, Target> TARGETS = new HashMap<>();
    private static long clientTick;

    private CompressionGunSounds() {}

    private static SoundEvent external(String namespace, String path) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused()) {
            if (level == null) clear();
            return;
        }
        clientTick++;

        Vec3 listener = minecraft.gameRenderer.getMainCamera().getPosition();
        Set<UUID> holding = new HashSet<>();
        for (Player player : level.players()) {
            if (!isUsingGun(player) || player.position().distanceTo(listener) > HEARING_RANGE) continue;
            UUID id = player.getUUID();
            holding.add(id);
            GUNS.computeIfAbsent(id, key -> Spool.gun(player)).tick(player.getTicksUsingItem(),
                    CompressionGunTank.hasPower(player, player.getUseItem()), CompressionBeamRenderer.chargeTicks(id));
        }
        Iterator<Map.Entry<UUID, Spool>> guns = GUNS.entrySet().iterator();
        while (guns.hasNext()) {
            Map.Entry<UUID, Spool> entry = guns.next();
            if (holding.contains(entry.getKey())) continue;
            entry.getValue().release();
            guns.remove();
        }

        Iterator<Map.Entry<SubspaceCompressorCoreBlockEntity, Spool>> cores = CORES.entrySet().iterator();
        while (cores.hasNext()) {
            Map.Entry<SubspaceCompressorCoreBlockEntity, Spool> entry = cores.next();
            SubspaceCompressorCoreBlockEntity core = entry.getKey();
            if (core.isRemoved() || core.getLevel() != level) {
                entry.getValue().silence();
                cores.remove();
                continue;
            }
            if (!core.isSpooling() || centre(core).distanceTo(listener) > HEARING_RANGE) {
                entry.getValue().release();
                cores.remove();
                continue;
            }
            float progress = core.spoolProgress(0.0F);
            entry.getValue().tick((int) progress, true, progress);
        }

        Iterator<Map.Entry<MountedCompressionCannonBaseBlockEntity, Cannon>> cannons = CANNONS.entrySet().iterator();
        while (cannons.hasNext()) {
            Map.Entry<MountedCompressionCannonBaseBlockEntity, Cannon> entry = cannons.next();
            MountedCompressionCannonBaseBlockEntity base = entry.getKey();
            if (base.isRemoved() || base.getLevel() != level) {
                entry.getValue().silence();
                cannons.remove();
                continue;
            }
            if (!(base.isFed() || base.isFiring()) || centre(base).distanceTo(listener) > HEARING_RANGE) {
                entry.getValue().release();
                cannons.remove();
                continue;
            }
            entry.getValue().tick();
        }

        TARGETS.values().removeIf(target -> target.tick());
        ResizeSounds.tick(level, listener);
        CompressionSoundInstance.mix(listener);
    }

    public static void clear() {
        GUNS.values().forEach(Spool::silence);
        GUNS.clear();
        CORES.values().forEach(Spool::silence);
        CORES.clear();
        CANNONS.values().forEach(Cannon::silence);
        CANNONS.clear();
        TARGETS.values().forEach(Target::silence);
        TARGETS.clear();
        ResizeSounds.clear();
        CompressionSoundInstance.forgetAll();
    }

    public static void compressor(SubspaceCompressorCoreBlockEntity core) {
        if (core == null || !core.isSpooling() || CORES.containsKey(core)) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (core.getLevel() != minecraft.level) return;
        if (centre(core).distanceTo(minecraft.gameRenderer.getMainCamera().getPosition()) > HEARING_RANGE) return;
        CORES.put(core, Spool.core(core));
    }

    public static void cannon(MountedCompressionCannonBaseBlockEntity base, UUID sourceId) {
        if (base == null || !(base.isFed() || base.isFiring()) || CANNONS.containsKey(base)) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (base.getLevel() != minecraft.level) return;
        if (centre(base).distanceTo(minecraft.gameRenderer.getMainCamera().getPosition()) > HEARING_RANGE) return;
        CANNONS.put(base, new Cannon(base, sourceId));
    }

    static boolean voices(UUID subLevelId) {
        return subLevelId != null
                && (TARGETS.containsKey(subLevelId) || TARGETS.containsKey(CompressionFieldRenderer.rootOf(subLevelId)));
    }

    public static void fieldBegun(UUID subLevelId, UUID rootId, UUID sourceId, boolean beam, boolean growing) {
        if (!beam || subLevelId == null) return;
        if (rootId != null && !rootId.equals(subLevelId)) return;
        ClientLevel level = Minecraft.getInstance().level;
        Player source = level == null || sourceId == null ? null : level.getPlayerByUUID(sourceId);

        Target target = TARGETS.computeIfAbsent(subLevelId, Target::new);
        target.growing = growing;
        target.handheld = source != null && isUsingGun(source);
        target.source = source;
    }

    public static void fieldPulsed(UUID subLevelId, double stepFrom, double stepTo) {
        Target target = targetFor(subLevelId);
        if (target != null) target.pulsed(stepFrom, stepTo);
    }

    public static void fieldReleased(UUID subLevelId) {
        Target target = targetFor(subLevelId);
        if (target != null) target.release();
    }

    private static Target targetFor(UUID subLevelId) {
        if (subLevelId == null) return null;
        Target target = TARGETS.get(subLevelId);
        return target != null ? target : TARGETS.get(CompressionFieldRenderer.rootOf(subLevelId));
    }

    private static boolean isUsingGun(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof CompressionGunItem;
    }

    private static CompressionSoundInstance play(SoundEvent event, SoundAnchor at, float volume, float pitch) {
        return CompressionSoundInstance.play(event, at, volume, pitch, false, 0);
    }

    private static CompressionSoundInstance loop(SoundEvent event, SoundAnchor at, float volume, int fadeInTicks) {
        return loop(event, at, volume, 1.0F, fadeInTicks);
    }

    private static CompressionSoundInstance loop(SoundEvent event, SoundAnchor at, float volume, float pitch, int fadeInTicks) {
        return CompressionSoundInstance.play(event, at, volume, pitch, true, fadeInTicks);
    }

    static float detune() {
        return 1.0F + (RANDOM.nextFloat() - 0.5F) * 0.08F;
    }

    private static void fade(CompressionSoundInstance sound, int ticks) {
        if (sound != null) sound.fadeOut(ticks);
    }

    private static final class Spool {
        private final SoundAnchor at;
        private final boolean wand;
        private int ticks;
        private boolean kickedOnly;
        private boolean beamed;
        private CompressionSoundInstance spinUp;
        private CompressionSoundInstance cogLoop;
        private CompressionSoundInstance sweep;
        private CompressionSoundInstance fwoomp;
        private CompressionSoundInstance idle;
        private CompressionSoundInstance hum;

        private Spool(SoundAnchor at, boolean wand) {
            this.at = at;
            this.wand = wand;
        }

        static Spool gun(Player player) {
            return new Spool(SoundAnchor.on(player, () -> player.isRemoved() ? null
                    : player.position().add(0.0D, player.getBbHeight() * 0.7D, 0.0D)), true);
        }

        static Spool core(SubspaceCompressorCoreBlockEntity core) {
            return new Spool(new SoundAnchor(() -> core.isRemoved() ? null : centre(core), () -> scaleOf(core)), false);
        }

        void tick(int ticks, boolean powered, float beamClock) {
            this.ticks = ticks;
            if (this.kickedOnly) return;

            boolean joining = this.spinUp == null && this.cogLoop == null && this.ticks >= CompressionGunItem.SPIN_UP_TICKS;
            if (this.spinUp == null && !joining) this.spinUp = play(ModSounds.COG_SPINUP.get(), this.at, 1.0F, 1.0F);

            if (!powered) {
                if (this.ticks >= CompressionGunItem.SPIN_KICK_TICKS) {
                    release();
                    this.kickedOnly = true;
                }
                return;
            }

            if (this.ticks >= CompressionGunItem.SPIN_UP_TICKS && this.cogLoop == null) {
                this.cogLoop = loop(ModSounds.COG_LOOP.get(), this.at, 1.0F, joining ? 4 : 0);
                if (!joining) {
                    play(SoundEvents.FLINTANDSTEEL_USE, this.at, 0.25F, 1.0F + (RANDOM.nextFloat() - 0.5F) * 0.4F);
                    this.sweep = play(ModSounds.SWEEP.get(), this.at, 0.75F, 1.0F);
                }
            }
            if (this.wand && !joining && beamClock >= CompressionGunItem.CHARGE_TICKS - FWOOMP_LEAD_TICKS && this.fwoomp == null) {
                this.fwoomp = play(FWOOMP, this.at, 1.0F, 1.0F);
            }
            if (beamClock >= CompressionGunItem.CHARGE_TICKS && !this.beamed) {
                this.beamed = true;
                if (this.wand) {
                    play(STAFF_IGNITE, this.at, 1.0F, STAFF_PITCH);
                    this.idle = loop(STAFF_IDLE, this.at, 1.0F, IDLE_PITCH, 0);
                }
                this.hum = loop(ModSounds.BEAM_HUM.get(), this.at, HUM_VOLUME, detune(), 4);
            }
        }

        void release() {
            if (this.kickedOnly) return;
            fade(this.spinUp, 1);
            fade(this.cogLoop, 1);
            play(spinDown(CompressionGunItem.spinFraction(this.ticks)), this.at, 1.0F, 1.0F);

            fade(this.sweep, 2);
            if (!this.beamed) fade(this.fwoomp, 2);
            if (this.beamed) {
                fade(this.hum, 4);
                if (this.wand) {
                    fade(this.idle, 2);
                    play(STAFF_EXTINGUISH, this.at, 1.0F, STAFF_PITCH);
                }
            }
            if (this.ticks >= CompressionGunItem.SPIN_UP_TICKS) {
                play(SoundEvents.CANDLE_EXTINGUISH, this.at, 0.25F, 0.7F);
                play(STEAM, this.at, 0.5F, 0.7F);
            }
        }

        void silence() {
            for (CompressionSoundInstance sound : new CompressionSoundInstance[] {
                    this.spinUp, this.cogLoop, this.sweep, this.fwoomp, this.idle, this.hum}) {
                if (sound != null) sound.stopNow();
            }
        }

        private static SoundEvent spinDown(float fraction) {
            if (fraction > 0.875F) return ModSounds.COG_SPINDOWN_100.get();
            if (fraction > 0.625F) return ModSounds.COG_SPINDOWN_75.get();
            if (fraction > 0.375F) return ModSounds.COG_SPINDOWN_50.get();
            return ModSounds.COG_SPINDOWN_25.get();
        }
    }

    private static Vec3 centre(BlockEntity block) {
        return centre(block.getLevel(), block.getBlockPos());
    }

    private static double scaleOf(BlockEntity block) {
        return Sable.HELPER.getContaining(block.getLevel(), block.getBlockPos()) instanceof ClientSubLevel subLevel
                && !subLevel.isRemoved() ? subLevel.renderPose().scale().x() : ScaleBounds.FULL;
    }

    private static Vec3 centre(Level level, BlockPos pos) {
        Vec3 centre = Vec3.atCenterOf(pos);
        if (Sable.HELPER.getContaining(level, pos) instanceof ClientSubLevel subLevel && !subLevel.isRemoved()) {
            Vector3d world = subLevel.renderPose().transformPosition(new Vector3d(centre.x, centre.y, centre.z));
            return new Vec3(world.x, world.y, world.z);
        }
        return centre;
    }

    private static final class Cannon {
        private static final float SWEEP_CLIP_TICKS = 32.0F;

        private final MountedCompressionCannonBaseBlockEntity base;
        private final UUID sourceId;
        private final SoundAnchor at;
        private final SoundAnchor muzzle;
        private boolean started;
        private boolean joined;
        private boolean beamed;
        private CompressionSoundInstance sweep;
        private CompressionSoundInstance fwoomp;
        private CompressionSoundInstance idle;
        private CompressionSoundInstance hum;

        private Cannon(MountedCompressionCannonBaseBlockEntity base, UUID sourceId) {
            this.base = base;
            this.sourceId = sourceId;
            this.at = new SoundAnchor(() -> base.isRemoved() ? null : centre(base), () -> scaleOf(base));
            this.muzzle = new SoundAnchor(() -> {
                if (base.isRemoved()) return null;
                BlockPos nose = MountedCompressionCannonBaseBlock.muzzle(base.getLevel(), base.getBlockPos());
                return centre(base.getLevel(), nose == null ? base.getBlockPos() : nose);
            }, () -> scaleOf(base));
        }

        void tick() {
            float charge = this.base.chargeProgress(0.0F);
            float full = MountedCompressionCannonBaseBlockEntity.chargeTicks(this.base.barrelCount());
            if (!this.started) {
                this.started = true;
                this.joined = this.base.isFiring() || charge > MountedCompressionCannonBaseBlockEntity.SWEEP_START_TICKS;
                if (!this.joined) {
                    play(SoundEvents.FLINTANDSTEEL_USE, this.at, 0.25F, 1.0F + (RANDOM.nextFloat() - 0.5F) * 0.4F);
                    float pitch = Math.max(0.5F, Math.min(2.0F, SWEEP_CLIP_TICKS / Math.max(1.0F, full)));
                    this.sweep = play(ModSounds.SWEEP.get(), this.at, 0.75F, pitch);
                }
            }
            if (!this.joined && this.fwoomp == null && charge >= full - FWOOMP_LEAD_TICKS) {
                this.fwoomp = play(FWOOMP, this.muzzle, 1.0F, 1.0F);
            }
            if (!this.beamed && CompressionBeamRenderer.chargeTicks(this.sourceId) >= CompressionGunItem.CHARGE_TICKS) {
                this.beamed = true;
                if (!this.joined) play(STAFF_IGNITE, this.muzzle, 1.0F, STAFF_PITCH);
                this.idle = loop(STAFF_IDLE, this.muzzle, 1.0F, IDLE_PITCH, this.joined ? 4 : 0);
                this.hum = loop(ModSounds.BEAM_HUM.get(), this.muzzle, HUM_VOLUME, detune(), 4);
            }
        }

        void release() {
            fade(this.sweep, 2);
            if (!this.beamed) fade(this.fwoomp, 2);
            if (this.beamed) {
                fade(this.idle, 2);
                fade(this.hum, 4);
                play(STAFF_EXTINGUISH, this.muzzle, 1.0F, STAFF_PITCH);
            }
            play(SoundEvents.CANDLE_EXTINGUISH, this.at, 0.25F, 0.7F);
            play(STEAM, this.at, 0.5F, 0.7F);
        }

        void silence() {
            for (CompressionSoundInstance sound : new CompressionSoundInstance[] {
                    this.sweep, this.fwoomp, this.idle, this.hum}) {
                if (sound != null) sound.stopNow();
            }
        }
    }

    private static final class Target {
        private static final float ACQUIRE_VOLUME = 0.8F;

        private final UUID subLevelId;
        private final Supplier<Vec3> at;
        private boolean growing;
        private boolean handheld;
        private Player source;
        private boolean released;
        private int pulses;
        private long sirenAt = -1L;
        private double stepFrom = Double.NaN;
        private double stepTo = Double.NaN;
        private final List<CompressionSoundInstance> acquire = new ArrayList<>();
        private final List<ResizeSounds.Siren> sirens = new ArrayList<>();

        private Target(UUID subLevelId) {
            this.subLevelId = subLevelId;
            this.at = () -> CompressionFieldRenderer.anchor(subLevelId);
        }

        private List<Supplier<Vec3>> anchors() {
            List<Supplier<Vec3>> anchors = new ArrayList<>(2);
            anchors.add(this.at);
            if (this.source != null && !this.source.isRemoved()) anchors.add(ResizeSounds.around(this.source));
            return anchors;
        }

        private double scale() {
            ClientLevel level = Minecraft.getInstance().level;
            SubLevelContainer container = level == null ? null : SubLevelContainer.getContainer(level);
            SubLevel target = container == null ? null : container.getSubLevel(this.subLevelId);
            return target == null ? ScaleBounds.FULL : Pym.scale().of(target);
        }

        boolean tick() {
            float front = this.released ? 0.0F : CompressionFieldRenderer.frontActivity(this.subLevelId);
            if (front > 0.01F) {
                if (this.acquire.isEmpty()) {
                    for (Supplier<Vec3> anchor : anchors()) this.acquire.add(loop(ModSounds.ACQUIRE.get(), new SoundAnchor(anchor, this::scale), ACQUIRE_VOLUME * front, ACQUIRE_PITCH * detune(), 2));
                } else {
                    for (CompressionSoundInstance sound : this.acquire) sound.setVolume(ACQUIRE_VOLUME * front, 2);
                }
            } else {
                fadeAcquire();
            }

            if (!this.released && this.sirenAt >= 0L && clientTick >= this.sirenAt) {
                this.sirenAt = -1L;
                fadeSirens(1);
                for (Supplier<Vec3> anchor : anchors()) this.sirens.add(ResizeSounds.Siren.start(this.growing, this.stepFrom, this.stepTo, anchor));
            }
            this.sirens.removeIf(ResizeSounds.Siren::tick);

            boolean fieldGone = !CompressionFieldRenderer.isActive(this.subLevelId);
            return (this.released || fieldGone) && this.acquire.isEmpty() && this.sirens.isEmpty() && this.sirenAt < 0L;
        }

        void pulsed(double stepFrom, double stepTo) {
            this.stepFrom = stepFrom;
            this.stepTo = stepTo;
            this.sirenAt = clientTick + (this.handheld && this.pulses == 0 ? 0 : BeamSession.PULSE_LEAD_TICKS);
            this.pulses++;
        }

        void release() {
            this.released = true;
            this.sirenAt = -1L;
            fadeAcquire();
            fadeSirens(3);
        }

        void silence() {
            this.acquire.forEach(CompressionSoundInstance::stopNow);
            this.acquire.clear();
            this.sirens.forEach(ResizeSounds.Siren::stopNow);
            this.sirens.clear();
        }

        private void fadeAcquire() {
            this.acquire.forEach(sound -> sound.fadeOut(3));
            this.acquire.clear();
        }

        private void fadeSirens(int ticks) {
            this.sirens.forEach(siren -> siren.fade(ticks));
            this.sirens.clear();
        }
    }
}
