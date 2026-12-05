package com.misterblusky9.pocket.config;

import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.EnumMap;
import java.util.Map;

public final class DeviceRanges {
    public enum PvpScalingMode {
        ON,
        OFF,
        PERSONAL_ON,
        PERSONAL_OFF;

        public boolean personal() {
            return this == PERSONAL_ON || this == PERSONAL_OFF;
        }

        public boolean defaultAllowed() {
            return this == ON || this == PERSONAL_ON;
        }
    }

    public enum Scope {
        WORLD,
        SURVIVAL,
        CREATIVE
    }

    public enum Device {
        BLOCK_SHRINKRAYS(Scope.WORLD, "", "World scaling limits", new ScaleBounds(1.0D / 64.0D, 16.0D)),
        COMPRESSION_GUN(Scope.SURVIVAL, "compressionGun", "Compression guns", new ScaleBounds(1.0D / 16.0D, 2.0D)),
        PERSONAL_COMPRESSOR(Scope.SURVIVAL, "personalCompressor", "Personal Subspace Compressor", new ScaleBounds(1.0D / 64.0D, 16.0D)),
        STATIC_COMPRESSOR(Scope.SURVIVAL, "staticCompressor", "Static Subspace Compressor", ScaleBounds.SAFE),
        CREATIVE_SHRINK_RAY(Scope.CREATIVE, "creativeShrinkRay", "Creative Shrinkray", new ScaleBounds(1.0D / 32.0D, ScaleBounds.SAFE.max())),
        CREATIVE_PSC(Scope.CREATIVE, "creativePsc", "Creative PSC", new ScaleBounds(1.0D / 64.0D, 16.0D));

        private final Scope scope;
        private final String key;
        private final String label;
        private final ScaleBounds defaults;

        Device(Scope scope, String key, String label, ScaleBounds defaults) {
            this.scope = scope;
            this.key = key;
            this.label = label;
            this.defaults = defaults;
        }

        public Scope scope() {
            return this.scope;
        }
    }

    private static final double CONFIG_FLOOR = 1.0E-6D;
    private static final double CONFIG_CEILING = 1.0E6D;

    public static final ModConfigSpec SPEC;
    private static final Map<Device, ModConfigSpec.DoubleValue> MIN = new EnumMap<>(Device.class);
    private static final Map<Device, ModConfigSpec.DoubleValue> MAX = new EnumMap<>(Device.class);
    private static final ModConfigSpec.EnumValue<PvpScalingMode> PVP_SCALING_MODE;
    private static final ModConfigSpec.BooleanValue ALLOW_PVP_SCALING_TOGGLE;
    private static final ModConfigSpec.IntValue KNIFE_MAX_BLOCKS;
    private static final ModConfigSpec.DoubleValue TANK_BONUS_PER_CAPACITY_LEVEL;
    private static final ModConfigSpec.DoubleValue HAT_SEAT_MIN_WEARER_RATIO;

    private static final ModConfigSpec.DoubleValue MOUNTED_CANNON_RANGE;
    private static final ModConfigSpec.DoubleValue MOUNTED_CANNON_DROP;
    private static final ModConfigSpec.BooleanValue LIVE_CASES_HELD;
    private static final ModConfigSpec.BooleanValue LIVE_CASES_HOTBAR;
    private static final ModConfigSpec.BooleanValue LIVE_CASES_ARMOR;
    private static final ModConfigSpec.BooleanValue LIVE_CASES_DEPOTS;

    private static final ModConfigSpec.BooleanValue PLAYER_SCALE_TIMER;
    private static final ModConfigSpec.BooleanValue SIZE_DROWNING;
    private static final ModConfigSpec.DoubleValue MINI_DROWN_START;
    private static final ModConfigSpec.DoubleValue MINI_DROWN_FULL;
    private static final ModConfigSpec.DoubleValue WUMBO_DROWN_START;
    private static final ModConfigSpec.DoubleValue WUMBO_DROWN_FULL;
    private static final ModConfigSpec.IntValue DROWN_BREATH_SECONDS;
    private static final double DEFAULT_MINI_DROWN_START = 10.0D;
    private static final double DEFAULT_MINI_DROWN_FULL = 32.0D;
    private static final double DEFAULT_WUMBO_DROWN_START = 4.0D;
    private static final double DEFAULT_WUMBO_DROWN_FULL = 8.0D;
    private static final int DEFAULT_DROWN_BREATH_SECONDS = 300;
    private static final ModConfigSpec.IntValue[] MINI_SECONDS = new ModConfigSpec.IntValue[4];
    private static final ModConfigSpec.IntValue[] WUMBO_SECONDS = new ModConfigSpec.IntValue[4];
    private static final int[] DEFAULT_MINI_SECONDS = {300, 120, 30, 10};
    private static final int[] DEFAULT_WUMBO_SECONDS = {150, 60, 15, 5};
    private static final String[] LEVEL_KEYS = {"levelI", "levelII", "levelIII", "levelIV"};

    public static final double DEFAULT_MOUNTED_CANNON_RANGE = 128.0D;
    public static final double DEFAULT_MOUNTED_CANNON_DROP = 16.0D;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment(
                "The world's scaling limits: the smallest and largest scale anything can reach in survival play.",
                "The Shrinkray Controls and every block they drive (Subspace Compressor Cores, Mounted Compression Cannons,",
                "Portable Subspace Compressors, Shrinkpads) use exactly this range. Every other survival device stays inside it.",
                "Defaults are 1/64 (0.015625) to 16. Pym's well-tested band is 1/16 (0.0625) to 8; wider values are less tested.")
                .push("worldScaleLimits");
        defineRange(builder, Device.BLOCK_SHRINKRAYS);
        for (Device device : Device.values()) {
            if (device.scope != Scope.SURVIVAL) continue;
            builder.comment(device.label + ": a narrower range for this device, always kept inside the world's limits.")
                    .push(device.key);
            defineRange(builder, device);
            builder.pop();
        }
        builder.pop();

        builder.comment(
                "Creative tools ignore the world's limits. These ranges set their slider and scroll stops;",
                "their number box accepts any scale.").push("creativeScaleLimits");
        for (Device device : Device.values()) {
            if (device.scope != Scope.CREATIVE) continue;
            builder.push(device.key);
            defineRange(builder, device);
            builder.pop();
        }
        builder.pop();

        builder.comment(
                "Controls whether players may resize other players.",
                "ON: always allowed; OFF: always blocked; PERSONAL_ON/OFF: PSC owners choose, using that default.")
                .push("pvpScaling");
        PVP_SCALING_MODE = builder.defineEnum("mode", PvpScalingMode.PERSONAL_ON);
        ALLOW_PVP_SCALING_TOGGLE = builder.comment(
                "Whether personal-mode players may change their PVP Scaling preference from the PSC menu.")
                .define("allowPlayersToToggleInPsc", true);
        builder.pop();

        builder.push("pocketKnife");
        KNIFE_MAX_BLOCKS = builder.comment(
                "Largest sublevel, in blocks, the Pocket Knife may cut. 0 means no limit.")
                .defineInRange("maxBlocks", 32_768, 0, Integer.MAX_VALUE);
        builder.pop();

        builder.push("levititeTanks");
        TANK_BONUS_PER_CAPACITY_LEVEL = builder.comment(
                "Fraction of the base levitite tank added per level of Create's Capacity enchantment, on Compression Guns and the Personal Subspace Compressor.")
                .defineInRange("bonusPerCapacityLevel", 1.0D / 3.0D, 0.0D, 100.0D);
        builder.pop();

        builder.push("hatSeats");
        HAT_SEAT_MIN_WEARER_RATIO = builder.comment(
                "Smallest a hat's wearer may be relative to anyone riding a seat on that hat. 0.25 means a rider may be at most 4x the wearer's size. 0 means no limit.")
                .defineInRange("minWearerToRiderScale", 0.25D, 0.0D, 1.0D);
        builder.pop();

        builder.comment("Mounted Compression Cannon behaviour.").push("mountedCompressionCannon");
        MOUNTED_CANNON_RANGE = builder.comment(
                "How far a Mounted Compression Cannon's lasso reaches, in the cannon's own blocks:",
                "on a craft scaled to 1/16 it reaches 1/16 as far in the world.")
                .defineInRange("maxTargetRange", DEFAULT_MOUNTED_CANNON_RANGE, 1.0D, 1024.0D);
        MOUNTED_CANNON_DROP = builder.comment(
                "How far a Mounted Compression Cannon's beam has fallen by full range, in the cannon's own blocks.",
                "The beam bends down along a gravity arc; 0 fires dead straight.")
                .defineInRange("beamDropAtMaxRange", DEFAULT_MOUNTED_CANNON_DROP, 0.0D, 1024.0D);
        builder.pop();

        builder.comment(
                "Where a filled Pocket Case runs its build live, so its preview shows machines and redstone working.",
                "Anywhere switched off shows the build as it was last saved. Live cases are experimental.")
                .push("liveCases");
        LIVE_CASES_HELD = builder.comment("Cases in a player's main hand or offhand.")
                .define("held", false);
        LIVE_CASES_HOTBAR = builder.comment("Cases in a player's other hotbar slots.")
                .define("hotbar", false);
        LIVE_CASES_ARMOR = builder.comment("Cases worn in a player's armour slots.")
                .define("armor", false);
        LIVE_CASES_DEPOTS = builder.comment("Cases sitting on a Create depot.")
                .define("depots", false);
        builder.pop();

        builder.push("playerScaleTimer");
        PLAYER_SCALE_TIMER = builder.define("enabled", true);
        builder.push("drowning");
        SIZE_DROWNING = builder.define("enabled", true);
        MINI_DROWN_START = builder.defineInRange("miniStartsAt", DEFAULT_MINI_DROWN_START, 1.0D, CONFIG_CEILING);
        MINI_DROWN_FULL = builder.defineInRange("miniFullAt", DEFAULT_MINI_DROWN_FULL, 1.0D, CONFIG_CEILING);
        WUMBO_DROWN_START = builder.defineInRange("wumboStartsAt", DEFAULT_WUMBO_DROWN_START, 1.0D, CONFIG_CEILING);
        WUMBO_DROWN_FULL = builder.defineInRange("wumboFullAt", DEFAULT_WUMBO_DROWN_FULL, 1.0D, CONFIG_CEILING);
        DROWN_BREATH_SECONDS = builder.defineInRange("breathSecondsAtStart", DEFAULT_DROWN_BREATH_SECONDS, 15, 86_400);
        builder.pop();
        builder.push("mini");
        for (int i = 0; i < LEVEL_KEYS.length; i++) {
            MINI_SECONDS[i] = builder.defineInRange(LEVEL_KEYS[i], DEFAULT_MINI_SECONDS[i], 1, 86_400);
        }
        builder.pop();
        builder.push("wumbo");
        for (int i = 0; i < LEVEL_KEYS.length; i++) {
            WUMBO_SECONDS[i] = builder.defineInRange(LEVEL_KEYS[i], DEFAULT_WUMBO_SECONDS[i], 1, 86_400);
        }
        builder.pop();
        builder.pop();

        SPEC = builder.build();
    }

    public static void register(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, SPEC);
    }

    public static PvpScalingMode pvpScalingMode() {
        return SPEC.isLoaded() ? PVP_SCALING_MODE.get() : PvpScalingMode.PERSONAL_ON;
    }

    public static boolean allowPlayersToTogglePvpScaling() {
        return !SPEC.isLoaded() || ALLOW_PVP_SCALING_TOGGLE.get();
    }

    public static int knifeMaxBlocks() {
        return SPEC.isLoaded() ? KNIFE_MAX_BLOCKS.get() : 32_768;
    }

    public static int knifeMaxMovedBlocks() {
        int range;
        try {
            range = dev.simulated_team.simulated.service.SimConfigService.INSTANCE.server().assembly.honeyGlueRange.get();
        } catch (RuntimeException e) {
            range = 48;
        }
        long side = Math.max(1, range);
        return (int) Math.min(Integer.MAX_VALUE, side * side * side);
    }

    public static double tankBonusPerCapacityLevel() {
        return SPEC.isLoaded() ? TANK_BONUS_PER_CAPACITY_LEVEL.get() : 1.0D / 3.0D;
    }

    public static double hatSeatMinWearerRatio() {
        return SPEC.isLoaded() ? HAT_SEAT_MIN_WEARER_RATIO.get() : 0.25D;
    }

    public static double mountedCannonRange() {
        return SPEC.isLoaded() ? MOUNTED_CANNON_RANGE.get() : DEFAULT_MOUNTED_CANNON_RANGE;
    }

    public static double mountedCannonDrop() {
        return SPEC.isLoaded() ? MOUNTED_CANNON_DROP.get() : DEFAULT_MOUNTED_CANNON_DROP;
    }

    public static boolean liveCasesHeld() {
        return SPEC.isLoaded() && LIVE_CASES_HELD.get();
    }

    public static boolean liveCasesHotbar() {
        return SPEC.isLoaded() && LIVE_CASES_HOTBAR.get();
    }

    public static boolean liveCasesArmor() {
        return SPEC.isLoaded() && LIVE_CASES_ARMOR.get();
    }

    public static boolean liveCasesDepots() {
        return SPEC.isLoaded() && LIVE_CASES_DEPOTS.get();
    }

    public static double drownStart(boolean mini) {
        if (!SPEC.isLoaded()) return mini ? DEFAULT_MINI_DROWN_START : DEFAULT_WUMBO_DROWN_START;
        return (mini ? MINI_DROWN_START : WUMBO_DROWN_START).get();
    }

    public static double drownFull(boolean mini) {
        if (!SPEC.isLoaded()) return mini ? DEFAULT_MINI_DROWN_FULL : DEFAULT_WUMBO_DROWN_FULL;
        return (mini ? MINI_DROWN_FULL : WUMBO_DROWN_FULL).get();
    }

    public static int drownBreathSeconds() {
        return SPEC.isLoaded() ? DROWN_BREATH_SECONDS.get() : DEFAULT_DROWN_BREATH_SECONDS;
    }

    public static boolean sizeDrowningEnabled() {
        return !SPEC.isLoaded() || SIZE_DROWNING.get();
    }

    public static boolean playerScaleTimerEnabled() {
        return !SPEC.isLoaded() || PLAYER_SCALE_TIMER.get();
    }

    public static int playerScaleSeconds(boolean wumbo, int level) {
        int index = Math.max(0, Math.min(LEVEL_KEYS.length - 1, level));
        if (!SPEC.isLoaded()) return wumbo ? DEFAULT_WUMBO_SECONDS[index] : DEFAULT_MINI_SECONDS[index];
        return (wumbo ? WUMBO_SECONDS : MINI_SECONDS)[index].get();
    }

    public static ScaleBounds of(Device device) {
        ScaleBounds own = configured(device);
        if (device.scope != Scope.SURVIVAL) return own;
        ScaleBounds world = configured(Device.BLOCK_SHRINKRAYS);
        return new ScaleBounds(world.clamp(own.min()), world.clamp(own.max()));
    }

    private static ScaleBounds configured(Device device) {
        if (!SPEC.isLoaded()) return device.defaults;
        ScaleBounds reach = Pym.resize().reachable();
        double min = reach.clamp(MIN.get(device).get());
        double max = reach.clamp(MAX.get(device).get());
        return new ScaleBounds(Math.min(min, max), Math.max(min, max));
    }

    private static void defineRange(ModConfigSpec.Builder builder, Device device) {
        MIN.put(device, builder.comment(device.label + ": smallest scale.")
                .defineInRange("min", device.defaults.min(), CONFIG_FLOOR, CONFIG_CEILING));
        MAX.put(device, builder.comment(device.label + ": largest scale.")
                .defineInRange("max", device.defaults.max(), CONFIG_FLOOR, CONFIG_CEILING));
    }

    private DeviceRanges() {}
}
