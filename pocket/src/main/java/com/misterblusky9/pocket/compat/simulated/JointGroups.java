package com.misterblusky9.pocket.compat.simulated;

import com.misterblusky9.pym.api.Pym;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class JointGroups {
    public record Target(UUID uuid, Vec3i delta) {}

    private enum PosFormat { ARRAY, LONG }

    private record PartnerKeys(String uuid, String pos, PosFormat format) {}

    private static final List<PartnerKeys> PARTNERS = List.of(
            new PartnerKeys("SubLevelID", "SwivelPlate", PosFormat.ARRAY),
            new PartnerKeys("ParentSubLevelId", "ParentPos", PosFormat.ARRAY),
            new PartnerKeys("GoalSubLevel", "Goal", PosFormat.LONG),
            new PartnerKeys("OtherConnectorSubLevelId", "OtherConnector", PosFormat.ARRAY));

    private static final List<String> PARENT_KEYS = List.of("pym_parent", "pocket_parent");

    public static Set<ServerSubLevel> partners(ServerSubLevelContainer container, ServerSubLevel subLevel) {
        Set<ServerSubLevel> partners = new LinkedHashSet<>();
        if (container == null || subLevel == null || subLevel.isRemoved()) return partners;
        for (ServerSubLevel other : container.getAllSubLevels()) {
            if (other == subLevel || other.isRemoved()) continue;
            if (declares(subLevel, other) || declares(other, subLevel)) partners.add(other);
        }
        return partners;
    }

    private static boolean declares(ServerSubLevel from, ServerSubLevel to) {
        for (BlockEntitySubLevelActor actor : from.getPlot().getBlockEntityActors()) {
            if (actor instanceof RopeStrandHolderBlockEntity) continue;
            Iterable<SubLevel> dependencies = actor.sable$getConnectionDependencies();
            if (dependencies == null) continue;
            for (SubLevel dependency : dependencies) {
                if (dependency == to) return true;
            }
        }
        return false;
    }

    public record Assembly(Set<ServerSubLevel> members, boolean complete, boolean tiedToWorld) {}

    private record Partner(@Nullable UUID id, BlockPos pos) {}

    public static Assembly assembly(ServerSubLevelContainer container, ServerSubLevel origin) {
        ServerLevel level = origin.getLevel();
        WeldStore store = WeldStore.get(level);
        Set<ServerSubLevel> members = new LinkedHashSet<>();
        Deque<ServerSubLevel> queue = new ArrayDeque<>();
        members.add(origin);
        queue.add(origin);
        boolean complete = true;
        boolean tied = false;
        while (!queue.isEmpty()) {
            ServerSubLevel at = queue.removeFirst();
            tied |= Pym.connections().isAnchoredToWorld(at);
            Set<UUID> joined = new LinkedHashSet<>(Pym.connections().neighbours(at));
            for (WeldRecord record : store.touching(at.getUniqueId())) {
                if (record.worldAnchored()) tied = true;
                else joined.add(record.other(at.getUniqueId()));
            }
            for (ServerSubLevel partner : partners(container, at)) joined.add(partner.getUniqueId());
            for (Partner partner : declared(at)) {
                boolean present = level.isLoaded(partner.pos()) && !level.getBlockState(partner.pos()).isAir();
                if (partner.id() == null) tied |= present && Sable.HELPER.getContaining(level, partner.pos()) == null;
                else if (present || awaiting(container, partner)) joined.add(partner.id());
            }
            for (UUID id : joined) {
                if (!(container.getSubLevel(id) instanceof ServerSubLevel member) || member.isRemoved()) complete = false;
                else if (members.add(member)) queue.add(member);
            }
        }
        return new Assembly(members, complete, tied);
    }

    private static boolean awaiting(ServerSubLevelContainer container, Partner partner) {
        if (container.getSubLevel(partner.id()) != null || !container.inBounds(partner.pos())) return false;
        int x = (partner.pos().getX() >> 4 >> container.getLogPlotSize()) - container.getOrigin().x;
        int z = (partner.pos().getZ() >> 4 >> container.getLogPlotSize()) - container.getOrigin().y;
        return container.getOccupancy().get(container.getIndex(x, z));
    }

    private static List<Partner> declared(ServerSubLevel subLevel) {
        List<Partner> declared = new ArrayList<>();
        for (CompoundTag entry : blockEntities(subLevel)) {
            for (PartnerKeys keys : PARTNERS) {
                BlockPos pos = position(entry, keys);
                if (pos != null) declared.add(new Partner(entry.hasUUID(keys.uuid()) ? entry.getUUID(keys.uuid()) : null, pos));
            }
        }
        return declared;
    }

    public static Set<UUID> named(ServerSubLevel subLevel, Set<UUID> members) {
        Set<UUID> named = new LinkedHashSet<>();
        for (CompoundTag entry : blockEntities(subLevel)) {
            for (PartnerKeys keys : PARTNERS) {
                BlockPos pos = position(entry, keys);
                if (pos != null && entry.hasUUID(keys.uuid()) && members.contains(entry.getUUID(keys.uuid()))
                        && !subLevel.getLevel().getBlockState(pos).isAir()) named.add(entry.getUUID(keys.uuid()));
                entry.remove(keys.uuid());
            }
            collect(entry, members, named);
        }
        named.remove(subLevel.getUniqueId());
        return named;
    }

    private static void collect(Tag tag, Set<UUID> members, Set<UUID> named) {
        if (tag instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys()) collect(compound.get(key), members, named);
        } else if (tag instanceof ListTag list) {
            for (Tag entry : list) collect(entry, members, named);
        } else if (tag instanceof IntArrayTag array && array.size() == 4) {
            UUID id = NbtUtils.loadUUID(array);
            if (members.contains(id)) named.add(id);
        }
    }

    private static List<CompoundTag> blockEntities(ServerSubLevel subLevel) {
        List<CompoundTag> entries = new ArrayList<>();
        for (PlotChunkHolder holder : subLevel.getPlot().getLoadedChunks())
            for (BlockEntity entity : holder.getChunk().getBlockEntities().values())
                if (!entity.isRemoved()) entries.add(entity.saveWithoutMetadata(subLevel.getLevel().registryAccess()));
        return entries;
    }

    private static @Nullable BlockPos position(CompoundTag entry, PartnerKeys keys) {
        if (!entry.contains(keys.pos())) return null;
        return keys.format() == PosFormat.LONG ? BlockPos.of(entry.getLong(keys.pos()))
                : NbtUtils.readBlockPos(entry, keys.pos()).orElse(null);
    }

    public static void breakRopes(ServerSubLevel subLevel) {
        List<RopeStrandHolderBehavior> holders = new ArrayList<>();
        for (BlockEntitySubLevelActor actor : subLevel.getPlot().getBlockEntityActors()) {
            if (!(actor instanceof RopeStrandHolderBlockEntity holder)) continue;
            RopeStrandHolderBehavior behavior = holder.getBehavior();
            if (behavior != null && behavior.isAttached()) holders.add(behavior);
        }
        for (RopeStrandHolderBehavior behavior : holders) {
            if (behavior.isAttached()) behavior.destroy();
        }
    }

    public static void remap(CompoundTag payload, Map<UUID, Target> identities) {
        CompoundTag chunks = payload.getCompound("plot").getCompound("chunks");
        for (String key : chunks.getAllKeys()) {
            ListTag entries = chunks.getCompound(key).getList("block_entities", Tag.TAG_COMPOUND);
            for (int i = 0; i < entries.size(); i++) remapBlockEntity(entries.getCompound(i), identities);
        }
        if (payload.contains("user_data", Tag.TAG_COMPOUND)) {
            CompoundTag userData = payload.getCompound("user_data");
            for (String parentKey : PARENT_KEYS) {
                if (!userData.hasUUID(parentKey)) continue;
                Target target = identities.get(userData.getUUID(parentKey));
                if (target != null) userData.putUUID(parentKey, target.uuid());
            }
        }
    }

    private static void remapBlockEntity(CompoundTag entry, Map<UUID, Target> identities) {
        for (PartnerKeys keys : PARTNERS) {
            if (!entry.hasUUID(keys.uuid())) continue;
            Target target = identities.get(entry.getUUID(keys.uuid()));
            if (target == null) continue;
            entry.putUUID(keys.uuid(), target.uuid());
            if (!entry.contains(keys.pos())) continue;
            if (keys.format() == PosFormat.LONG) {
                entry.putLong(keys.pos(), BlockPos.of(entry.getLong(keys.pos())).offset(target.delta()).asLong());
            } else {
                NbtUtils.readBlockPos(entry, keys.pos()).ifPresent(pos ->
                        entry.put(keys.pos(), NbtUtils.writeBlockPos(pos.offset(target.delta()))));
            }
        }
    }

    private JointGroups() {}
}
