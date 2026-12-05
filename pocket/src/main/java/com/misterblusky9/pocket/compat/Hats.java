package com.misterblusky9.pocket.compat;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniondc;
import org.joml.Vector3dc;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

public final class Hats {
    public interface Stand {
        BlockPos pos();

        ItemStack activator();

        void edit(UnaryOperator<ItemStack> change);

        @Nullable UUID hat();

        int size();

        int[] offset();
    }

    public record LostHat(UUID token, ServerLevel level, ItemStack item, boolean missing, long modified) {}

    public interface Bridge {
        boolean isHat(@Nullable SubLevel subLevel);

        boolean onStand(@Nullable SubLevel subLevel);

        boolean isDummy(BlockState state);

        @Nullable ServerSubLevel standBuild(ServerSubLevel found);

        @Nullable ServerSubLevel release(ServerSubLevel standBuild, Player player, Predicate<ServerSubLevel> ready);

        @Nullable ServerSubLevel unfold(ServerSubLevel part);

        boolean locked(Level level, BlockPos pos, Player player);

        @Nullable Stand standBase(Level level, BlockHitResult hit);

        @Nullable Stand standAt(Level level, BlockPos pos);

        boolean locks(Stand stand, Player player);

        @Nullable ServerSubLevel liveHat(@Nullable UUID token);

        @Nullable SubLevel mirror(@Nullable UUID token);

        @Nullable UUID token(ItemStack stack);

        @Nullable String creator(ItemStack stack);

        ItemStack plain(ItemStack stack);

        List<LostHat> lost(MinecraftServer server, Set<UUID> held);

        boolean stillLost(LostHat lost);

        ItemStack take(LostHat lost);

        @Nullable LostHat store(ServerLevel level, ItemStack stack);

        @Nullable ItemStack duplicate(ServerLevel level, ItemStack stack);

        void discardClone(ServerLevel level, UUID token);

        boolean mount(ServerSubLevel target, Set<UUID> riders, UUID small, Quaterniondc orientation,
                      Vector3dc smallAnchor, Vector3dc targetAnchor);
    }

    private static final Bridge NONE = new Bridge() {
        @Override public boolean isHat(@Nullable SubLevel subLevel) { return false; }
        @Override public boolean onStand(@Nullable SubLevel subLevel) { return false; }
        @Override public boolean isDummy(BlockState state) { return false; }
        @Override public @Nullable ServerSubLevel standBuild(ServerSubLevel found) { return null; }
        @Override public @Nullable ServerSubLevel release(ServerSubLevel standBuild, Player player,
                                                         Predicate<ServerSubLevel> ready) { return null; }
        @Override public @Nullable ServerSubLevel unfold(ServerSubLevel part) { return part; }
        @Override public boolean locked(Level level, BlockPos pos, Player player) { return false; }
        @Override public @Nullable Stand standBase(Level level, BlockHitResult hit) { return null; }
        @Override public @Nullable Stand standAt(Level level, BlockPos pos) { return null; }
        @Override public boolean locks(Stand stand, Player player) { return false; }
        @Override public @Nullable ServerSubLevel liveHat(@Nullable UUID token) { return null; }
        @Override public @Nullable SubLevel mirror(@Nullable UUID token) { return null; }
        @Override public @Nullable UUID token(ItemStack stack) { return null; }
        @Override public @Nullable String creator(ItemStack stack) { return null; }
        @Override public ItemStack plain(ItemStack stack) { return stack; }
        @Override public List<LostHat> lost(MinecraftServer server, Set<UUID> held) { return List.of(); }
        @Override public boolean stillLost(LostHat lost) { return false; }
        @Override public ItemStack take(LostHat lost) { return lost.item().copy(); }
        @Override public @Nullable LostHat store(ServerLevel level, ItemStack stack) { return null; }
        @Override public @Nullable ItemStack duplicate(ServerLevel level, ItemStack stack) { return null; }
        @Override public void discardClone(ServerLevel level, UUID token) {}
        @Override public boolean mount(ServerSubLevel target, Set<UUID> riders, UUID small, Quaterniondc orientation,
                                       Vector3dc smallAnchor, Vector3dc targetAnchor) { return false; }
    };

    private static Bridge bridge = NONE;

    public static void install(Bridge installed) {
        bridge = installed;
    }

    public static Bridge get() {
        return bridge;
    }

    public static boolean isHat(@Nullable SubLevel subLevel) {
        return bridge.isHat(subLevel);
    }

    public static boolean hatItem(ItemStack stack) {
        return bridge.token(stack) != null;
    }

    public static boolean isHatPlot(SubLevel subLevel) {
        return bridge.isDummy(subLevel.getLevel().getBlockState(subLevel.getPlot().getCenterBlock()));
    }

    private Hats() {}
}
