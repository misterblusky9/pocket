package com.misterblusky9.pocket.effect;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.compat.ragdolls.Ragdolls;
import com.misterblusky9.pocket.compression.PersonalScale;
import com.misterblusky9.pocket.config.DeviceRanges;
import com.misterblusky9.pocket.fluid.ModFluids;
import com.misterblusky9.pocket.scale.CompressionStage;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class WarpedOilResize {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, PocketSized.MOD_ID);

    public static final int DRINK_TICKS = 1200;
    public static final int EAT_TICKS = 100;
    public static final int TOUCH_MIN_TICKS = 100;
    public static final int TOUCH_MAX_TICKS = 600;
    public static final int REROLL_TICKS = 80;
    public static final double SMALLEST = 0.25D;
    public static final double LARGEST = 2.0D;

    public record State(double from, double to, double remembered, int left, int soaked, boolean drunk) {
        private static final Codec<State> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.DOUBLE.fieldOf("from").forGetter(State::from),
                Codec.DOUBLE.fieldOf("to").forGetter(State::to),
                Codec.DOUBLE.fieldOf("remembered").forGetter(State::remembered),
                Codec.INT.fieldOf("left").forGetter(State::left),
                Codec.INT.optionalFieldOf("soaked", 0).forGetter(State::soaked),
                Codec.BOOL.optionalFieldOf("drunk", false).forGetter(State::drunk)
        ).apply(instance, State::new));

        private State ticked(boolean soaking) {
            return new State(this.from, this.to, this.remembered, this.left - 1, soaking ? this.soaked + 1 : DRY, this.drunk);
        }
    }

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<State>> STATE = ATTACHMENTS.register(
            "warped_oil_resize",
            () -> AttachmentType.builder(() -> new State(1.0D, 1.0D, 1.0D, 0, 0, false)).serialize(State.CODEC).build());

    private static final int DRY = -1;

    private WarpedOilResize() {}

    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || entity instanceof Player) return;
        if (!entity.level().isClientSide()) tick(entity);
    }

    public static void drink(LivingEntity entity) {
        if (!entity.isAlive() || entity.level().isClientSide()) return;
        roll(entity, active(entity), Pym.entities().target(entity), DRINK_TICKS, true);
    }

    public static void eat(LivingEntity entity) {
        if (!entity.isAlive() || entity.level().isClientSide()) return;
        State state = active(entity);
        int ticks = state == null ? EAT_TICKS : Math.max(state.left(), EAT_TICKS);
        roll(entity, state, Pym.entities().target(entity), ticks, state != null && state.drunk());
    }

    static int tick(LivingEntity entity) {
        if (!entity.isAlive()) return 0;
        State state = active(entity);
        boolean soaking = soaking(entity);
        if (state == null) {
            if (!soaking) return 0;
            int ticks = touchTicks(entity);
            return roll(entity, null, Pym.entities().target(entity), ticks, false) ? ticks : 0;
        }
        if (ragdolled(entity)) return state.left();
        if (state.left() <= 1) {
            finish(entity, state);
            return 0;
        }
        State next = state.ticked(soaking);
        if (soaking && (state.soaked() == DRY || next.soaked() >= REROLL_TICKS)) {
            int ticks = next.drunk() ? next.left() : touchTicks(entity);
            if (roll(entity, next, next.from(), ticks, next.drunk())) return ticks;
        }
        entity.setData(STATE, next);
        return next.left();
    }

    private static boolean soaking(LivingEntity entity) {
        return entity.isInFluidType(ModFluids.WARPED_OIL_TYPE.get());
    }

    private static int touchTicks(LivingEntity entity) {
        return entity.getRandom().nextIntBetweenInclusive(TOUCH_MIN_TICKS, TOUCH_MAX_TICKS);
    }

    static void forget(LivingEntity entity) {
        if (entity.hasData(STATE)) entity.removeData(STATE);
    }

    public static void followed(Entity entity, double scale) {
        if (!entity.hasData(STATE) || !ScaleBounds.isValid(scale)) return;
        State state = entity.getData(STATE);
        double ratio = scale / state.to();
        entity.setData(STATE, new State(state.from() * ratio, scale, state.remembered() * ratio,
                state.left(), state.soaked(), state.drunk()));
    }

    private static State active(LivingEntity entity) {
        if (!entity.hasData(STATE)) return null;
        State state = entity.getData(STATE);
        if (ScaleBounds.same(Pym.entities().target(entity), state.to())) return state;
        entity.removeData(STATE);
        return null;
    }

    private static boolean roll(LivingEntity entity, State state, double base, int ticks, boolean drunk) {
        if (entity instanceof ArmorStand || entity.isSpectator() || ragdolled(entity)) return false;
        if (!ScaleBounds.isValid(base)) return false;

        double smallest = limit(entity, base, base * SMALLEST);
        double largest = limit(entity, base, base * LARGEST);
        double next = CompressionStage.snap(smallest + entity.getRandom().nextDouble() * (largest - smallest));

        double from = state == null ? base : state.from();
        double remembered = state != null ? state.remembered()
                : entity instanceof ServerPlayer player ? PersonalScale.currentScale(player) : base;
        if (!Pym.entities().setScale(entity, next, resizeTicks())) return false;
        if (entity instanceof ServerPlayer player) PersonalScale.remember(player, next);
        entity.setData(STATE, new State(from, next, remembered, ticks, soaking(entity) ? 0 : DRY, drunk));
        return true;
    }

    private static void finish(LivingEntity entity, State state) {
        entity.removeData(STATE);
        if (!Pym.entities().setScale(entity, state.from(), resizeTicks())) return;
        if (entity instanceof ServerPlayer player) PersonalScale.remember(player, state.remembered());
    }

    private static double limit(LivingEntity entity, double current, double goal) {
        ScaleBounds bounds = DeviceRanges.of(entity instanceof Player
                ? DeviceRanges.Device.PERSONAL_COMPRESSOR : DeviceRanges.Device.BLOCK_SHRINKRAYS);
        return Math.max(Math.min(current, bounds.min()), Math.min(Math.max(current, bounds.max()), goal));
    }

    private static int resizeTicks() {
        return (int) Pym.resize().defaultTransitionTicks();
    }

    private static boolean ragdolled(LivingEntity entity) {
        return entity instanceof ServerPlayer player && Ragdolls.isRagdolled(player);
    }
}
