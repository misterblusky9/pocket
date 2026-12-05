package com.misterblusky9.pocket.compat.suityourself;

import com.misterblusky9.pocket.block.FacadeAlignment;
import com.misterblusky9.pocket.block.HelmBearingBlockEntity;
import com.misterblusky9.pocket.compat.Hats;
import com.misterblusky9.pocket.compat.simulated.CrossScaleWeldSync;
import com.misterblusky9.pocket.compat.simulated.WeldRecord;
import com.misterblusky9.pocket.compat.simulated.WeldRuntime;
import com.misterblusky9.pocket.compat.simulated.WeldStore;
import com.misterblusky9.pocket.item.CaseSeal;
import com.misterblusky9.pocket.item.ModDataComponents;
import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pocket.legacy.LegacyHats;
import com.misterblusky9.pym.api.Detached;
import com.misterblusky9.pym.api.Hosted;
import com.misterblusky9.suityourself.api.HatExtension;
import com.misterblusky9.suityourself.api.SuitYourselfApi;
import com.misterblusky9.suityourself.block.HatStandBlock;
import com.misterblusky9.suityourself.block.HatStandBlockEntity;
import com.misterblusky9.suityourself.block.ModBlocks;
import com.misterblusky9.suityourself.build.BuildHostBlock;
import com.misterblusky9.suityourself.build.BuildHostBlockEntity;
import com.misterblusky9.suityourself.build.BuildSites;
import com.misterblusky9.suityourself.build.CarriedBuilds;
import com.misterblusky9.suityourself.build.HatLocks;
import com.misterblusky9.suityourself.build.HatStorage;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniondc;
import org.joml.Vector3dc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

public final class SuitYourselfCompat implements Hats.Bridge, HatExtension {
    private record Pending(ServerLevel level, BlockPos pos) {}

    private static final Deque<Pending> STANDS = new ArrayDeque<>();

    public static void register(IEventBus modBus) {
        SuitYourselfCompat compat = new SuitYourselfCompat();
        Hats.install(compat);
        SuitYourselfApi.register(compat);
        NeoForge.EVENT_BUS.addListener(SuitYourselfCompat::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(SuitYourselfCompat::onServerTick);
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        for (BlockEntity entity : chunk.getBlockEntities().values())
            if (entity instanceof BuildHostBlockEntity stand && LegacyHats.isLegacyHat(stand.getActivator()))
                STANDS.add(new Pending(level, stand.getBlockPos()));
    }

    private static void onServerTick(ServerTickEvent.Pre event) {
        while (!STANDS.isEmpty()) {
            Pending pending = STANDS.poll();
            if (!pending.level().isLoaded(pending.pos())
                    || !(pending.level().getBlockEntity(pending.pos()) instanceof BuildHostBlockEntity stand)) continue;
            BlockPos pos = stand.getBlockPos();
            stand.editActivator(hat -> {
                ItemStack plain = LegacyHats.convert(pending.level(), hat, filled -> Containers.dropItemStack(
                        pending.level(), pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, filled));
                return plain == null ? hat : plain;
            });
        }
    }

    @Override
    public boolean isHat(@Nullable SubLevel subLevel) {
        if (subLevel == null) return false;
        if (subLevel.getLevel().isClientSide) return SuitYourselfClientCompat.isHat(subLevel);
        return CarriedBuilds.belongsToHat(subLevel);
    }

    @Override
    public boolean onStand(@Nullable SubLevel subLevel) {
        if (subLevel == null) return false;
        if (subLevel.getLevel().isClientSide) return SuitYourselfClientCompat.onStand(subLevel);
        ServerSubLevel root = Hosted.rootOf(subLevel);
        return BuildSites.isAttached(root != null ? root : subLevel);
    }

    @Override
    public boolean isDummy(BlockState state) {
        return state.is(ModBlocks.HAT_DUMMY.get());
    }

    @Override
    public @Nullable ServerSubLevel standBuild(ServerSubLevel found) {
        ServerSubLevel root = Hosted.rootOf(found);
        ServerSubLevel hat = root != null ? root : found;
        return BuildSites.hostOf(hat) != null ? hat : null;
    }

    @Override
    public @Nullable ServerSubLevel release(ServerSubLevel standBuild, Player player, Predicate<ServerSubLevel> ready) {
        BuildHostBlockEntity host = BuildSites.hostOf(standBuild);
        ServerSubLevel released = host == null ? null : host.release(player, ready);
        int[] anchor = released == null ? null : BuildSites.anchor(released.getUserDataTag());
        if (anchor != null) PocketCaseItem.hatAnchor(released, anchor);
        return released;
    }

    @Override
    public @Nullable ServerSubLevel unfold(ServerSubLevel part) {
        return BuildSites.unfold(part);
    }

    @Override
    public boolean locked(Level level, BlockPos pos, Player player) {
        return HatLocks.locked(level, pos, player);
    }

    @Override
    public @Nullable Hats.Stand standBase(Level level, BlockHitResult hit) {
        return view(HatLocks.base(level, hit));
    }

    @Override
    public @Nullable Hats.Stand standAt(Level level, BlockPos pos) {
        BuildHostBlockEntity stand = HatLocks.standAt(level, pos);
        return view(stand != null ? stand : HatLocks.standOf(level, pos));
    }

    @Override
    public boolean locks(Hats.Stand stand, Player player) {
        return stand instanceof View view && HatLocks.locks(view.stand, player);
    }

    @Override
    public @Nullable ServerSubLevel liveHat(@Nullable UUID token) {
        return token == null ? null : BuildSites.live(token);
    }

    @Override
    public @Nullable SubLevel mirror(@Nullable UUID token) {
        return SuitYourselfClientCompat.mirror(token);
    }

    private static @Nullable Hats.Stand view(@Nullable BuildHostBlockEntity stand) {
        return stand == null ? null : new View(stand);
    }

    private record View(BuildHostBlockEntity stand) implements Hats.Stand {
        @Override
        public BlockPos pos() {
            return stand.getBlockPos();
        }

        @Override
        public ItemStack activator() {
            return stand.getActivator();
        }

        @Override
        public void edit(UnaryOperator<ItemStack> change) {
            stand.editActivator(change);
        }

        @Override
        public @Nullable UUID hat() {
            return stand.getHat();
        }

        @Override
        public int size() {
            return ((BuildHostBlock) stand.getBlockState().getBlock()).scaffoldSize();
        }

        @Override
        public int[] offset() {
            return stand.getOffset();
        }
    }

    @Override
    public @Nullable UUID token(ItemStack stack) {
        return BuildHostBlockEntity.token(stack);
    }

    @Override
    public @Nullable String creator(ItemStack stack) {
        return BuildHostBlockEntity.creator(stack);
    }

    @Override
    public ItemStack plain(ItemStack stack) {
        return BuildHostBlockEntity.plain(stack);
    }

    @Override
    public List<Hats.LostHat> lost(MinecraftServer server, Set<UUID> held) {
        List<Hats.LostHat> found = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            HatStorage storage = HatStorage.getOrLoad(level);
            for (UUID token : storage.tokens()) {
                if (held.contains(token) || BuildSites.live(token) != null || CarriedBuilds.holds(token)) continue;
                CompoundTag saved = storage.peek(token);
                if (saved == null || !BuildSites.hasStoredBuild(saved)) continue;
                ItemStack item = storage.carrier(token, level.registryAccess());
                boolean missing = item.isEmpty();
                if (missing) {
                    item = new ItemStack(Items.LEATHER_HELMET);
                    item.set(com.misterblusky9.suityourself.item.ModDataComponents.HEADWEAR_LAYER.get(),
                            HatStandBlockEntity.LAYER_REMOVED);
                    BuildHostBlockEntity.restore(item, token, storage.epoch(token));
                } else {
                    BuildHostBlockEntity.stampEpoch(item, storage.epoch(token));
                }
                found.add(new Hats.LostHat(token, level, item, missing, storage.modified(token)));
            }
        }
        return found;
    }

    @Override
    public boolean stillLost(Hats.LostHat lost) {
        return HatStorage.getOrLoad(lost.level()).contains(lost.token()) && BuildSites.live(lost.token()) == null
                && !CarriedBuilds.holds(lost.token());
    }

    @Override
    public ItemStack take(Hats.LostHat lost) {
        ItemStack item = lost.item().copy();
        BuildHostBlockEntity.stampEpoch(item, BuildSites.claim(lost.level(), lost.token()));
        return item;
    }

    @Override
    public @Nullable Hats.LostHat store(ServerLevel level, ItemStack stack) {
        UUID token = BuildHostBlockEntity.token(stack);
        if (token == null || BuildSites.live(token) != null || !BuildSites.current(level, token, stack)) return null;
        ServerLevel stored = BuildSites.storedIn(level, token);
        if (stored == null) return null;
        HatStorage storage = HatStorage.getOrLoad(stored);
        storage.remember(token, stack, level.registryAccess());
        return new Hats.LostHat(token, stored, stack.copy(), false, storage.modified(token));
    }

    @Override
    public @Nullable ItemStack duplicate(ServerLevel level, ItemStack stack) {
        return BuildSites.duplicate(level, stack);
    }

    @Override
    public void discardClone(ServerLevel level, UUID token) {
        BuildSites.discardClone(level, token);
    }

    @Override
    public boolean mount(ServerSubLevel target, Set<UUID> riders, UUID small, Quaterniondc orientation,
                         Vector3dc smallAnchor, Vector3dc targetAnchor) {
        return BuildSites.mount(target, riders, small, orientation, smallAnchor, targetAnchor);
    }

    @Override
    public boolean locks(ItemStack hat, Player player) {
        CaseSeal seal = hat.get(ModDataComponents.SEAL.get());
        return seal != null && !seal.canCut(player);
    }

    @Override
    public boolean sealed(ItemStack hat) {
        return hat.has(ModDataComponents.SEAL.get());
    }

    @Override
    public void stripped(ItemStack hat) {
        if (!LegacyHats.isLegacyHat(hat)) hat.remove(ModDataComponents.SEAL.get());
    }

    @Override
    public boolean prune(ServerLevel level, ServerSubLevel hat) {
        List<ServerSubLevel> children = Detached.children(hat);
        WeldStore store = WeldStore.get(level);
        boolean changed = false;
        Set<UUID> members = new HashSet<>();
        members.add(hat.getUniqueId());
        for (ServerSubLevel child : children) {
            members.add(child.getUniqueId());
            for (WeldRecord record : store.touching(child.getUniqueId())) {
                if (!WeldRuntime.glueLost(level, record)) continue;
                store.remove(record.weldId());
                changed = true;
            }
        }
        Set<UUID> reached = new HashSet<>();
        ArrayDeque<UUID> queue = new ArrayDeque<>();
        reached.add(hat.getUniqueId());
        queue.add(hat.getUniqueId());
        while (!queue.isEmpty()) {
            UUID id = queue.removeFirst();
            for (WeldRecord record : store.touching(id)) {
                UUID other = record.other(id);
                if (other != null && members.contains(other) && reached.add(other)) queue.add(other);
            }
        }
        for (ServerSubLevel child : children) {
            if (reached.contains(child.getUniqueId())) continue;
            Detached.release(child);
            changed = true;
        }
        if (changed) CrossScaleWeldSync.broadcast(level);
        return changed;
    }

    @Override
    public void store(CompoundTag saved, ServerSubLevel hat) {
        FacadeAlignment.store(saved, hat);
    }

    @Override
    public void restore(@Nullable ServerSubLevel hat, CompoundTag saved) {
        FacadeAlignment.restore(hat, saved);
    }

    @Override
    public void stamp(CompoundTag mirror, @Nullable CompoundTag userData) {
        FacadeAlignment.stamp(mirror, userData);
    }

    @Override
    public void carry(ServerSubLevel before, ServerSubLevel after) {
        FacadeAlignment.carry(before, after);
    }

    @Override
    public void disassemble(ServerSubLevel build) {
        if (build.isRemoved() || build.getPlot() == null) return;
        List<HelmBearingBlockEntity> helms = new ArrayList<>();
        for (PlotChunkHolder holder : build.getPlot().getLoadedChunks())
            for (BlockEntity entity : holder.getChunk().getBlockEntities().values())
                if (entity instanceof HelmBearingBlockEntity helm && !helm.isRemoved()) helms.add(helm);
        for (HelmBearingBlockEntity helm : helms) helm.disassemble();
    }

    private SuitYourselfCompat() {}
}
