package com.misterblusky9.pocket.effect;

import com.misterblusky9.pocket.compat.ragdolls.Ragdolls;
import com.misterblusky9.pocket.compression.PersonalScale;
import com.misterblusky9.pocket.config.DeviceRanges;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import com.misterblusky9.pocket.network.ScaleTimerSyncPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class PlayerScaleTimer {
    public static final int LEVELS = 4;

    private static final double TOLERANCE = 1.0E-6D;
    private static final int RESIZE_TICKS = (int) Pym.resize().defaultTransitionTicks();
    private static final double[] SHRINK_FLOORS = {0.5D, 0.125D, 0.0625D};
    private static final double[] GROW_CEILINGS = {2.0D, 4.0D, 8.0D};
    private static final int SURFACE_GRACE_TICKS = 20;

    private static final int BEAM_GRACE_TICKS = 2;
    private static final int BEAM_TOP_UP_TICKS = 80;
    public static final ResourceKey<Enchantment> SUBSPACE_SEAL = ResourceKey.create(
            Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath("pocket", "subspace_seal"));

    private static final String TIMER_KEY = "PocketScaleTimer";
    private static final int STEP_TICKS = 20;

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final Map<Player, State> CLIENT_STATES = new WeakHashMap<>();

    private static final class State {
        private UUID surface;
        private int surfaceLost;
        private long beamTime = Long.MIN_VALUE / 2;
        private long referenceTime = Long.MIN_VALUE;
        private double reference = 1.0D;
        private long drowningTime = Long.MIN_VALUE;
        private int pausedSent = Integer.MIN_VALUE;
        private Boolean ownedSent;
    }

    private static boolean clientOwned;

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
        State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        int oiled = WarpedOilResize.tick(player);
        boolean owned = owned(player);
        if (oiled > 0) {
            showOiled(player, oiled);
            sync(player, state, owned, -1);
            return;
        }
        boolean timed = owned && DeviceRanges.playerScaleTimerEnabled() && !player.isCreative() && !player.isSpectator();
        sync(player, state, owned, timed ? tickTimer(player, state) : stop(player));
    }

    private static int tickTimer(ServerPlayer player, State state) {
        double scale = Pym.entities().target(player);
        double ratio = comparedRatio(player, state, scale);
        if (Double.isNaN(ratio)) return Math.max(-1, state.pausedSent);
        if (same(scale, 1.0D)) return stop(player);

        boolean wumbo = scale > 1.0D;
        Holder<MobEffect> effect = wumbo ? ModEffects.WUMBO : ModEffects.MINI;
        Holder<MobEffect> other = wumbo ? ModEffects.MINI : ModEffects.WUMBO;
        if (player.hasEffect(other)) player.removeEffect(other);
        CompoundTag data = player.getPersistentData();
        CompoundTag timer = data.getCompound(TIMER_KEY);
        boolean fresh = !timer.contains("left", Tag.TAG_INT) || timer.getBoolean("wumbo") != wumbo;

        if (same(ratio, 1.0D) || Ragdolls.isRagdolled(player)) {
            show(player, effect, fresh ? 0 : timer.getInt("level"), MobEffectInstance.INFINITE_DURATION);
            return fresh ? -1 : timer.getInt("left");
        }

        int level = timerLevel(!wumbo, ratio);
        double retention = retention(player);
        int full = timerTicks(wumbo, level, retention);
        int left;
        if (fresh || timer.getInt("level") != level || !same(timer.getDouble("ratio"), ratio)) {
            left = full;
        } else {
            left = timer.getInt("left");
            double before = timer.getDouble("retention");
            if (Math.abs(before - retention) > TOLERANCE) {
                left = (int) Math.round(left * (full / (double) Math.max(1, timerTicks(wumbo, level, before))));
            }
            left = Math.min(left, full);
            boolean beamed = player.level().getGameTime() - state.beamTime <= BEAM_GRACE_TICKS;
            if (beamed && left <= full - Math.min(BEAM_TOP_UP_TICKS, full / 2)) left = full;
            else left--;
        }

        if (left <= 0) {
            data.remove(TIMER_KEY);
            show(player, effect, level, STEP_TICKS);
            step(player, scale);
            return -1;
        }

        timer.putInt("left", left);
        timer.putInt("level", level);
        timer.putBoolean("wumbo", wumbo);
        timer.putDouble("ratio", ratio);
        timer.putDouble("retention", retention);
        data.put(TIMER_KEY, timer);
        show(player, effect, level, left);
        return -1;
    }

    private static void showOiled(ServerPlayer player, int left) {
        double scale = Pym.entities().target(player);
        boolean mini = scale < 1.0D && !same(scale, 1.0D);
        boolean wumbo = scale > 1.0D && !same(scale, 1.0D);
        if (!mini && player.hasEffect(ModEffects.MINI)) player.removeEffect(ModEffects.MINI);
        if (!wumbo && player.hasEffect(ModEffects.WUMBO)) player.removeEffect(ModEffects.WUMBO);
        if (mini || wumbo) show(player, mini ? ModEffects.MINI : ModEffects.WUMBO, timerLevel(mini, scale), left);
    }

    private static boolean owned(ServerPlayer player) {
        return ScaleBounds.same(Pym.entities().target(player), PersonalScale.currentScale(player));
    }

    private static void show(ServerPlayer player, Holder<MobEffect> effect, int level, int ticks) {
        MobEffectInstance active = player.getEffect(effect);
        boolean infinite = ticks == MobEffectInstance.INFINITE_DURATION;
        int shown = infinite ? ticks : ticks + 1;
        if (active != null && active.getAmplifier() == level && active.isInfiniteDuration() == infinite
                && (infinite || Math.abs(active.getDuration() - shown) <= 1)) {
            return;
        }
        player.forceAddEffect(new MobEffectInstance(effect, shown, level, false, false, true), null);
    }

    private static void sync(ServerPlayer player, State state, boolean owned, int pausedTicks) {
        if (state.pausedSent == pausedTicks && Boolean.valueOf(owned).equals(state.ownedSent)) return;
        state.pausedSent = pausedTicks;
        state.ownedSent = owned;
        PacketDistributor.sendToPlayer(player, new ScaleTimerSyncPayload(owned, pausedTicks));
    }

    public static void acceptOwned(boolean owned) {
        clientOwned = owned;
    }

    private static int stop(ServerPlayer player) {
        player.getPersistentData().remove(TIMER_KEY);
        if (player.hasEffect(ModEffects.MINI)) player.removeEffect(ModEffects.MINI);
        if (player.hasEffect(ModEffects.WUMBO)) player.removeEffect(ModEffects.WUMBO);
        return -1;
    }

    public static void drankMilk(ServerPlayer player) {
        WarpedOilResize.forget(player);
        if (!player.isAlive() || !owned(player) || same(Pym.entities().target(player), 1.0D)) return;
        if (!Pym.entities().setScale(player, 1.0D, RESIZE_TICKS)) return;
        PersonalScale.remember(player, 1.0D);
        stop(player);
    }

    public static void inBeam(ServerPlayer player) {
        STATES.computeIfAbsent(player.getUUID(), id -> new State()).beamTime = player.level().getGameTime();
    }

    static int timerTicks(boolean wumbo, int level, double retention) {
        double speed = Math.max(TOLERANCE, 1.0D - Math.max(0.0D, Math.min(1.0D, retention)));
        return (int) Math.min(Integer.MAX_VALUE, Math.round(DeviceRanges.playerScaleSeconds(wumbo, level) * 20.0D / speed));
    }

    private static double retention(ServerPlayer player) {
        double value = player.getAttributeValue(ModAttributes.SIZE_RETENTION);
        return Double.isFinite(value) ? Math.max(0.0D, Math.min(1.0D, value)) : 0.0D;
    }

    public static void onBreathe(LivingBreatheEvent event) {
        if (!(event.getEntity() instanceof Player player) || !event.canBreathe()) return;
        if (!DeviceRanges.sizeDrowningEnabled() || player.isCreative() || player.isSpectator()) return;
        if (player instanceof ServerPlayer server ? !owned(server) : !player.isLocalPlayer() || !clientOwned) return;
        State state = state(player);
        double scale = Pym.entities().target(player);
        double ratio = comparedRatio(player, state, scale);
        if (Double.isNaN(ratio) || same(ratio, 1.0D)) return;
        double perTick = drownAirPerTick(scale < 1.0D, ratio, player.getMaxAirSupply());
        if (perTick <= 0.0D) return;
        event.setCanBreathe(false);
        long time = player.level().getGameTime();
        state.drowningTime = time;
        if (Math.floor(time * perTick) == Math.floor((time - 1) * perTick)) event.setConsumeAirAmount(0);
    }

    public static boolean sizeDrowning(Player player) {
        State state = player == null ? null : CLIENT_STATES.get(player);
        return state != null && state.drowningTime == player.level().getGameTime();
    }

    static double drownAirPerTick(boolean mini, double ratio, int maxAir) {
        double difference = ratio >= 1.0D ? ratio : 1.0D / ratio;
        double start = DeviceRanges.drownStart(mini);
        if (difference * (1.0D + TOLERANCE) < start) return 0.0D;
        double full = DeviceRanges.drownFull(mini);
        double vanilla = Math.max(1, maxAir) / 20.0D;
        double longest = Math.max(vanilla, DeviceRanges.drownBreathSeconds());
        double seconds = vanilla;
        if (full > start && difference < full) {
            double progress = Math.max(0.0D, Math.min(1.0D, Math.log(difference / start) / Math.log(full / start)));
            seconds = longest * Math.pow(vanilla / longest, progress);
        }
        return vanilla / seconds;
    }

    private static State state(Player player) {
        return player.level().isClientSide()
                ? CLIENT_STATES.computeIfAbsent(player, p -> new State())
                : STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    private static double comparedRatio(Player player, State state, double scale) {
        double reference = referenceScale(player, state);
        if (!ScaleBounds.isValid(scale) || !ScaleBounds.isValid(reference)) return Double.NaN;
        if (same(scale, 1.0D)) return 1.0D;
        double ratio = scale / reference;
        if (same(ratio, 1.0D)) return 1.0D;
        return ratio > 1.0D ? scale : ratio;
    }

    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        STATES.clear();
    }

    static int level(double ratio) {
        if (ratio < 1.0D) {
            for (int i = 0; i < SHRINK_FLOORS.length; i++) {
                if (ratio * (1.0D + TOLERANCE) >= SHRINK_FLOORS[i]) return i;
            }
        } else {
            for (int i = 0; i < GROW_CEILINGS.length; i++) {
                if (ratio * (1.0D - TOLERANCE) <= GROW_CEILINGS[i]) return i;
            }
        }
        return LEVELS - 1;
    }

    static int timerLevel(boolean mini, double ratio) {
        double difference = ratio >= 1.0D ? ratio : 1.0D / ratio;
        return level(mini ? 1.0D / difference : difference);
    }

    static double stepScale(double scale) {
        int level = level(scale);
        if (level == 0) return 1.0D;
        return scale < 1.0D ? SHRINK_FLOORS[level - 1] : GROW_CEILINGS[level - 1];
    }

    private static boolean same(double a, double b) {
        return Math.abs(Math.log(a / b)) <= TOLERANCE;
    }

    private static void step(ServerPlayer player, double scale) {
        double next = stepScale(scale);
        if (ScaleBounds.isValid(next) && Pym.entities().setScale(player, next, RESIZE_TICKS)) PersonalScale.remember(player, next);
    }

    private static double referenceScale(Player player, State state) {
        long time = player.level().getGameTime();
        if (state.referenceTime == time) return state.reference;
        SubLevel surface = surface(player, state);
        double scale = surface == null ? 1.0D
                : surface instanceof ServerSubLevel server ? Pym.scale().target(server) : Pym.scale().of(surface);
        state.reference = ScaleBounds.isValid(scale) ? scale : 1.0D;
        state.referenceTime = time;
        return state.reference;
    }

    private static SubLevel surface(Player player, State state) {
        SubLevel current = Sable.HELPER.getTrackingOrVehicleSubLevel(player);
        if (current == null) current = Sable.HELPER.getContaining(player);
        if (current != null && !current.isRemoved()) {
            state.surface = current.getUniqueId();
            state.surfaceLost = 0;
            return current;
        }
        if (state.surface == null) return null;
        boolean airborne = !player.onGround() && !player.isInWater() && !player.isFallFlying();
        if (++state.surfaceLost > SURFACE_GRACE_TICKS && !airborne) {
            state.surface = null;
            return null;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(player.level());
        SubLevel held = container == null ? null : container.getSubLevel(state.surface);
        if (held == null || held.isRemoved()) {
            state.surface = null;
            return null;
        }
        return held;
    }

    private PlayerScaleTimer() {}
}
