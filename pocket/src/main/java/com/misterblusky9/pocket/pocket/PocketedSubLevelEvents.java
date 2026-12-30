package com.misterblusky9.pocket.pocket;

import com.misterblusky9.pocket.compat.Hats;
import com.misterblusky9.pocket.compat.ragdolls.Ragdolls;
import com.misterblusky9.pym.api.PlotContents;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ScaleBounds;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.block.ModBlocks;
import com.misterblusky9.pym.api.Detached;
import com.misterblusky9.pym.api.Hosted;
import com.misterblusky9.pocket.item.ModItems;
import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pocket.debug.PocketTrace;
import com.misterblusky9.pocket.compat.simulated.CrossScaleWelds;
import com.misterblusky9.pocket.compat.simulated.JointGroups;
import com.misterblusky9.pocket.scale.CompressionStage;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelData;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelSerializer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public final class PocketedSubLevelEvents {
    public static final double PICKUP_SCALE_TOLERANCE = 0.0015D;
    private static final double ONE_BLOCK_TOLERANCE = 1.0D / 64.0D;

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown()) return;

        SubLevel found = findSubLevel(event);
        if (found == null) return;

        ItemStack held = event.getItemStack();
        if (!claims(player, found, held)) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (!(event.getLevel() instanceof ServerLevel serverLevel)
                || !(found instanceof ServerSubLevel target)) return;
        capture(serverLevel, player, target, held);
    }

    public static boolean claims(Player player, SubLevel found, ItemStack held) {
        if (Ragdolls.isPart(found)) return false;
        double settled = Pym.scale().settled(found);
        if (Math.abs(Pym.scale().of(found) - settled) > PICKUP_SCALE_TOLERANCE
                || !Pym.scale().isAt(found, settled)) return false;

        if (!PocketCaseItem.isContainer(held)) return false;

        ServerSubLevel host = found instanceof ServerSubLevel server ? Hats.get().standBuild(server) : null;
        boolean build = host != null || Hats.isHatPlot(found);
        return held.is(ModItems.CREATIVE_POCKET_CASE.get())
                || (build ? fitsPocket(player, PocketCaseItem.POCKETABLE_SCALE) : groupFitsPocket(player, found));
    }

    public static void capture(ServerLevel serverLevel, Player player, ServerSubLevel target, ItemStack held) {
        ServerSubLevel host = Hats.get().standBuild(target);
        if (host == null && (Detached.isOpen(target) || Hosted.isHosted(target))) {
            player.displayClientMessage(Component.translatable("pocket.message.cannot_pocket_mounted"), true);
            return;
        }
        List<ServerSubLevel> welded = host == null ? group(serverLevel, player, target) : List.of();
        if (welded == null) return;
        ServerSubLevel subLevel = host == null ? ready(serverLevel, player, target, welded) ? target : null
                : Hats.get().release(host, player, candidate -> ready(serverLevel, player, candidate, null));
        if (subLevel == null) return;
        pocket(serverLevel, player, subLevel, held, welded, host == null, result -> giveResult(player, result));
    }

    public static @Nullable ItemStack pack(ServerPlayer player, ServerSubLevel target) {
        ServerLevel level = target.getLevel();
        List<ServerSubLevel> welded = group(level, player, target);
        if (welded == null || !ready(level, player, target, welded)) return null;
        ItemStack[] packed = {null};
        pocket(level, player, target, new ItemStack(ModItems.CREATIVE_POCKET_CASE.get()), welded, true,
                result -> packed[0] = result);
        return packed[0];
    }

    private static Set<UUID> reach(ServerSubLevelContainer container, CrossScaleWelds.WeldGraph graph, UUID rootId) {
        Set<UUID> reached = new LinkedHashSet<>();
        ArrayDeque<UUID> queue = new ArrayDeque<>();
        reached.add(rootId);
        queue.add(rootId);
        while (!queue.isEmpty()) {
            UUID id = queue.poll();
            List<UUID> next = new ArrayList<>();
            if (graph.isEndpoint(id)) next.addAll(graph.component(id));
            if (container.getSubLevel(id) instanceof ServerSubLevel sub && !sub.isRemoved()) {
                for (ServerSubLevel partner : JointGroups.partners(container, sub)) next.add(partner.getUniqueId());
            }
            for (UUID found : next) {
                if (reached.add(found)) queue.add(found);
            }
        }
        return reached;
    }

    private static @Nullable List<ServerSubLevel> group(ServerLevel level, Player player, ServerSubLevel root) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return null;
        CrossScaleWelds.WeldGraph graph = CrossScaleWelds.snapshot(container);
        UUID rootId = root.getUniqueId();
        Set<UUID> reached = reach(container, graph, rootId);
        if (reached.size() == 1 && !graph.isEndpoint(rootId)) return List.of();
        for (UUID id : reached) {
            if (!graph.isEndpoint(id)) continue;
            if (graph.worldAnchored(id)) {
                player.displayClientMessage(Component.translatable("pocket.message.cut_world_welds_before_pocketing"), true);
                return null;
            }
            if (!graph.complete(id)) {
                player.displayClientMessage(Component.translatable("pocket.message.weld_group_unloaded"), true);
                return null;
            }
        }
        List<ServerSubLevel> members = new ArrayList<>();
        for (UUID id : reached) {
            if (id.equals(rootId)) continue;
            if (!(container.getSubLevel(id) instanceof ServerSubLevel member) || member.isRemoved()) {
                player.displayClientMessage(Component.translatable("pocket.message.weld_group_unloaded"), true);
                return null;
            }
            if (Detached.isDetached(member) || Hosted.isHosted(member)) {
                player.displayClientMessage(Component.translatable("pocket.message.cannot_pocket_mounted"), true);
                return null;
            }
            double settled = Pym.scale().settled(member);
            if (Math.abs(Pym.scale().of(member) - settled) > PICKUP_SCALE_TOLERANCE
                    || !Pym.scale().isAt(member, settled)) {
                player.displayClientMessage(Component.translatable("pocket.weld.still_scaling"), true);
                return null;
            }
            members.add(member);
        }
        return members;
    }

    private static boolean ready(ServerLevel level, Player player, ServerSubLevel subLevel,
                                 @Nullable List<ServerSubLevel> welded) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (welded == null && container != null && CrossScaleWelds.isWelded(container, subLevel)) {
            player.displayClientMessage(Component.translatable(CrossScaleWelds.POCKET_BLOCKED), true);
            return false;
        }

        if (NoPocket.refuses(player, subLevel)) return false;
        if (welded != null) {
            for (ServerSubLevel member : welded) {
                if (NoPocket.refuses(player, member)) return false;
            }
            int limit = Pym.resize().shrunkBlockLimit();
            for (ServerSubLevel member : welded) {
                PocketedEntities.disassembleContraptions(level, member);
                if (NoPocket.refuses(player, member)) return false;
                int blocks = Pym.resize().contents(member).blocks();
                if (blocks > limit) {
                    player.displayClientMessage(Component.translatable("pocket.message.hard_limit_ratio", blocks, limit), true);
                    return false;
                }
            }
        }

        PocketedEntities.disassembleContraptions(level, subLevel);
        if (NoPocket.refuses(player, subLevel)) return false;

        int blocks = Pym.resize().contents(subLevel).blocks();
        int limit = Pym.resize().shrunkBlockLimit();
        if (blocks > limit) {
            player.displayClientMessage(Component.translatable("pocket.message.hard_limit_ratio", blocks, limit), true);
            return false;
        }
        return true;
    }

    private static double sizeOf(Player player) {
        double size = player == null ? ScaleBounds.FULL : Pym.entities().scaleOf(player);
        return ScaleBounds.isValid(size) ? size : ScaleBounds.FULL;
    }

    public static boolean fitsPocket(Player player, double scale) {
        return scale <= (PocketCaseItem.POCKETABLE_SCALE + PICKUP_SCALE_TOLERANCE) * sizeOf(player);
    }

    public static boolean groupFitsPocket(Player player, SubLevel target) {
        List<SubLevel> members = loadedGroup(target);
        boolean tiny = true;
        for (SubLevel member : members) tiny &= fitsPocket(player, Pym.scale().settled(member));
        return tiny || fitsOneBlock(members, sizeOf(player));
    }

    private static List<SubLevel> loadedGroup(SubLevel target) {
        List<SubLevel> members = new ArrayList<>();
        members.add(target);
        SubLevelContainer container = SubLevelContainer.getContainer(target.getLevel());
        UUID rootId = target.getUniqueId();
        if (container == null || rootId == null) return members;
        CrossScaleWelds.WeldGraph graph = CrossScaleWelds.snapshot(container);
        Set<UUID> group = container instanceof ServerSubLevelContainer server
                ? reach(server, graph, rootId)
                : graph.isEndpoint(rootId) ? graph.component(rootId) : Set.of();
        for (UUID id : group) {
            if (id.equals(rootId)) continue;
            SubLevel member = container.getSubLevel(id);
            if (member != null && !member.isRemoved()) members.add(member);
        }
        return members;
    }

    private static boolean fitsOneBlock(List<SubLevel> members, double block) {
        Quaterniond upright = new Quaterniond(members.getFirst().logicalPose().orientation()).invert();
        Vector3d origin = new Vector3d(members.getFirst().logicalPose().position());
        Vector3d min = new Vector3d(Double.POSITIVE_INFINITY);
        Vector3d max = new Vector3d(Double.NEGATIVE_INFINITY);
        Vector3d corner = new Vector3d();
        for (SubLevel member : members) {
            double scale = Pym.scale().settled(member);
            if (scale >= block || ScaleBounds.same(scale, block)) return false;
            BoundingBox3ic bounds = member.getPlot().getBoundingBox();
            if (bounds == null || bounds.maxX() < bounds.minX()) return false;
            for (int i = 0; i < 8; i++) {
                corner.set((i & 1) == 0 ? bounds.minX() : bounds.maxX() + 1,
                        (i & 2) == 0 ? bounds.minY() : bounds.maxY() + 1,
                        (i & 4) == 0 ? bounds.minZ() : bounds.maxZ() + 1);
                member.logicalPose().transformPosition(corner);
                upright.transform(corner.sub(origin));
                min.min(corner);
                max.max(corner);
            }
        }
        double limit = (ScaleBounds.FULL + ONE_BLOCK_TOLERANCE) * block;
        max.sub(min);
        return max.x <= limit && max.y <= limit && max.z <= limit;
    }

    private static SubLevel findSubLevel(PlayerInteractEvent.RightClickBlock event) {
        SubLevel sub = Sable.HELPER.getContaining(event.getLevel(), event.getHitVec().getBlockPos());
        if (sub == null) sub = Sable.HELPER.getContaining(event.getLevel(), event.getHitVec().getLocation());
        return sub;
    }

    private static void pocket(
            ServerLevel level,
            Player player,
            ServerSubLevel subLevel,
            ItemStack packedInto,
            List<ServerSubLevel> welded,
            boolean grouped,
            Consumer<ItemStack> give
    ) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return;

        if (welded.isEmpty() && CrossScaleWelds.isWelded(container, subLevel)) {
            player.displayClientMessage(Component.translatable(CrossScaleWelds.POCKET_BLOCKED), true);
            return;
        }
        for (ServerSubLevel member : welded) {
            if (member.isRemoved()) return;
        }
        if (!grouped && !JointGroups.partners(container, subLevel).isEmpty()) {
            player.displayClientMessage(Component.translatable("pocket.message.cannot_pocket_joined"), true);
            return;
        }

        JointGroups.breakRopes(subLevel);
        for (ServerSubLevel member : welded) JointGroups.breakRopes(member);

        SubLevelData serialized = SubLevelSerializer.toData(subLevel, List.of());
        CompoundTag fullTag = serialized.fullTag().copy();
        PocketCaseItem.markDetachedPayload(fullTag);
        CompoundTag plotTag = fullTag.getCompound("plot");
        int plotX = plotTag.getInt("plot_x");
        int plotZ = plotTag.getInt("plot_z");
        UUID token = UUID.randomUUID();

        PlotContents canonicalMetrics = PocketCaseItem.prepareCapturedPayload(
                subLevel, fullTag, token, player);
        if (canonicalMetrics == null) return;

        List<CompoundTag> weldedPayloads = PocketCaseItem.captureWelded(subLevel, welded, fullTag, token, player);
        if (weldedPayloads == null) return;

        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(level);
        storage.put(token, fullTag);
        String displayName = subLevel.getName();
        boolean highDetailPlate = packedInto.is(ModItems.BRASS_DISPLAY_PLATE.get())
                || packedInto.is(ModItems.ANDESITE_DISPLAY_PLATE.get());
        int previewBudget = highDetailPlate
                ? PocketRenderSnapshot.DISPLAY_PLATE_PREVIEW_BLOCKS
                : PocketRenderSnapshot.MAX_PREVIEW_BLOCKS;
        PocketRenderSnapshot snapshot = PocketRenderSnapshot.capture(subLevel, player, previewBudget);

        var massTracker = subLevel.getMassTracker();
        double mass = massTracker == null ? 0.0D : massTracker.getMass();
        for (ServerSubLevel member : welded) {
            var memberMass = member.getMassTracker();
            if (memberMass != null && Double.isFinite(memberMass.getMass())) mass += memberMass.getMass();
        }

        ItemStack result = PocketCaseItem.createFilled(
                new ItemStack(ModItems.POCKETED_SUBLEVEL.get()), token, level,
                displayName, snapshot, canonicalMetrics.blocks(), canonicalMetrics.blockEntities(), mass);
        PocketCaseItem.setWeldedContents(result, fullTag);
        PocketCaseItem.setPackedBy(result, player.getGameProfile().getName());
        double settled = Pym.scale().settled(subLevel);
        PocketCaseItem.setPocketedScale(result, settled);
        PocketCaseItem.setFacadeOffset(result, com.misterblusky9.pocket.block.FacadeAlignment.of(subLevel));
        PocketCaseItem.recallCaseTurns(subLevel, result);
        PocketCaseItem.recallHatAnchor(subLevel, result);

        PocketCaseItem.setContainer(result, packedInto.isEmpty()
                ? new ItemStack(ModItems.EMPTY_BOX.get())
                : packedInto);

        boolean removedFromWorld = false;
        boolean resultGiven = false;
        try {
            PocketedEntities.capture(level, subLevel, fullTag);
            for (int i = 0; i < welded.size(); i++) {
                PocketedEntities.capture(level, welded.get(i), weldedPayloads.get(i));
            }
            storage.put(token, fullTag);
            storage.remember(token, result, level.registryAccess());
            subLevel.getPlot().kickAllEntities();
            for (ServerSubLevel member : welded) member.getPlot().kickAllEntities();

            UUID id = subLevel.getUniqueId();
            container.removeSubLevel(subLevel, SubLevelRemovalReason.REMOVED);
            removedFromWorld = true;
            for (ServerSubLevel member : welded) {
                if (!member.isRemoved()) container.removeSubLevel(member, SubLevelRemovalReason.REMOVED);
            }

            give.accept(result);
            resultGiven = true;

            storage.commitCapture(level, token,
                    player instanceof ServerPlayer sp ? sp : null);
            boolean payloadStored = storage.contains(token);
            boolean sourceFree = !container.getOccupancy().get(container.getIndex(plotX, plotZ));
            boolean sourceGone = container.getSubLevel(plotX, plotZ) == null;
            PocketTrace.debug(
                    "[PocketTransfer] capture commit token={} source={} plot=({}, {}) uuid={} "
                            + "payloadStored={} sourceFree={} liveRemoved={} blocks={} blockEntities={} "
                            + "entities={} backendValid={}",
                    token, level.dimension().location(), plotX, plotZ, id,
                    payloadStored, sourceFree, sourceGone,
                    canonicalMetrics.blocks(), canonicalMetrics.blockEntities(),
                    PocketedEntities.count(fullTag), payloadStored && sourceFree && sourceGone);
        } catch (RuntimeException exception) {
            if (!removedFromWorld) {
                storage.remove(token);
            } else if (!resultGiven) {
                give.accept(result);
            }
            player.displayClientMessage(Component.translatable(
                    removedFromWorld ? "pocket.message.capture_interrupted.preserved" : "pocket.message.capture_interrupted",
                    exception.getClass().getSimpleName()
            ), true);
            PocketTrace.logger().error(
                    "[PocketTransfer] capture failed token={} source={} plot=({}, {}) removedFromWorld={} "
                            + "payloadStored={} backendValid=false",
                    token, level.dimension().location(), plotX, plotZ, removedFromWorld,
                    storage.contains(token), exception);
        }
    }

    private static void giveResult(Player player, ItemStack result) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);

        if (!held.isEmpty()) held.shrink(1);

        if (held.isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, result);
        } else if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }

        player.getInventory().setChanged();
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.inventoryMenu.broadcastChanges();
            if (serverPlayer.containerMenu != serverPlayer.inventoryMenu) {
                serverPlayer.containerMenu.broadcastChanges();
            }
        }
    }

    private PocketedSubLevelEvents() {}
}
