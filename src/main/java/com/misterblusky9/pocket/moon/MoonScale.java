package com.misterblusky9.pocket.moon;

import com.misterblusky9.pocket.scale.ScaleLadder;
import com.misterblusky9.pym.api.ScaleBounds;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = "pocket")
public final class MoonScale {
    private static final String DATA_NAME = "pocket_moon_scale";
    private static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load);
    private static final int TRANSITION_TICKS = 9;
    private static final float EPSILON = 1.0E-6F;

    public static float get(MinecraftServer server) {
        return data(server).scale;
    }

    public static double rung(MinecraftServer server) {
        return rung(data(server).scale);
    }

    public static double targetRung(MinecraftServer server) {
        Data data = data(server);
        return rung(data.transitioning ? data.transitionTarget : data.scale);
    }

    public static double rung(double scale) {
        double best = ScaleBounds.FULL;
        double bestError = Double.MAX_VALUE;
        for (double rung : ScaleLadder.SAFE) {
            double error = Math.abs(rung - scale);
            if (error < bestError) {
                best = rung;
                bestError = error;
            }
        }
        return best;
    }

    public static double furthestRung(ScaleBounds limits, boolean growing) {
        double furthest = Double.NaN;
        for (double rung : ScaleLadder.SAFE) {
            if (!limits.contains(rung)) continue;
            if (growing) return rung;
            furthest = rung;
        }
        return Double.isNaN(furthest) ? rung(growing ? limits.max() : limits.min()) : furthest;
    }

    public static boolean isPresent(MinecraftServer server) {
        return data(server).present;
    }

    public static void setPresent(MinecraftServer server, boolean present) {
        if (server == null) return;
        Data data = data(server);
        if (data.present == present) return;
        data.present = present;
        data.setDirty();
        MoonScaleNetwork.broadcastPresence(present);
    }

    public static boolean isTransitioning(MinecraftServer server) {
        return data(server).transitioning;
    }

    public static boolean set(MinecraftServer server, float scale) {
        if (!Float.isFinite(scale) || scale < 0.0F) return false;
        Data data = data(server);
        data.scale = scale;
        data.transitionFrom = scale;
        data.transitionTarget = scale;
        data.transitionTicks = 0;
        data.transitioning = false;
        data.setDirty();
        MoonScaleNetwork.broadcast(scale);
        return true;
    }

    public static void transitionTo(MinecraftServer server, double scale) {
        if (server == null || !ScaleBounds.isValid(scale)) return;
        Data data = data(server);
        float target = (float) scale;
        if (data.transitioning && Math.abs(data.transitionTarget - target) <= EPSILON) return;
        if (Math.abs(data.scale - target) <= EPSILON) {
            data.scale = target;
            data.transitionFrom = target;
            data.transitionTarget = target;
            data.transitionTicks = 0;
            data.transitioning = false;
            data.setDirty();
            MoonScaleNetwork.broadcast(target);
            return;
        }
        data.transitionFrom = data.scale;
        data.transitionTarget = target;
        data.transitionTicks = 0;
        data.transitioning = true;
        data.setDirty();
    }

    static void tick(MinecraftServer server) {
        Data data = data(server);
        if (!data.transitioning) return;

        data.transitionTicks++;
        float progress = Math.min(1.0F, data.transitionTicks / (float) TRANSITION_TICKS);
        float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
        data.scale = data.transitionFrom + (data.transitionTarget - data.transitionFrom) * eased;

        if (progress >= 1.0F) {
            data.scale = data.transitionTarget;
            data.transitionFrom = data.scale;
            data.transitionTicks = 0;
            data.transitioning = false;
        }

        data.setDirty();
        MoonScaleNetwork.broadcast(data.scale);
    }

    @SubscribeEvent
    public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.serverLevel().getServer();
        MoonScaleNetwork.send(player, get(server));
        MoonScaleNetwork.sendPresence(player, isPresent(server));
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private static final class Data extends SavedData {
        private float scale = 1.0F;
        private float transitionFrom = 1.0F;
        private float transitionTarget = 1.0F;
        private int transitionTicks;
        private boolean transitioning;
        private boolean present = true;

        private static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            if (tag.contains("Present")) data.present = tag.getBoolean("Present");
            if (!tag.contains("Scale")) return data;
            float scale = tag.getFloat("Scale");
            if (Float.isFinite(scale) && scale >= 0.0F) {
                data.scale = scale;
                data.transitionFrom = scale;
                data.transitionTarget = scale;
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putFloat("Scale", this.scale);
            tag.putBoolean("Present", this.present);
            return tag;
        }
    }

    private MoonScale() {}
}
