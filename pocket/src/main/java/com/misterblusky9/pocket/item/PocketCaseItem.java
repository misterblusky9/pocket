package com.misterblusky9.pocket.item;

import com.misterblusky9.pym.api.ScaleBounds;
import com.misterblusky9.pocket.debug.PocketTrace;
import com.misterblusky9.pocket.block.ShrinkrayControlsBlockEntity;
import com.misterblusky9.pocket.compat.simulated.JointGroups;
import com.misterblusky9.pocket.compat.simulated.WeldTransfer;
import com.misterblusky9.pocket.compat.simulated.WeldStore;
import com.misterblusky9.pocket.pocket.DeploymentClearance;
import com.misterblusky9.pocket.pocket.NetherEvaporation;
import com.misterblusky9.pym.api.PlotContents;
import com.misterblusky9.pym.api.PlotEntities;
import com.misterblusky9.pym.api.Plots;
import com.misterblusky9.pym.api.PlotSources;
import com.misterblusky9.pocket.pocket.PocketRenderSnapshot;
import com.misterblusky9.pocket.pocket.PocketedSubLevelSavedData;
import com.misterblusky9.pocket.build.BuildSites;
import com.misterblusky9.pocket.build.CarriedBuilds;
import com.misterblusky9.pocket.pocket.CannonReleaseSource;
import com.misterblusky9.pym.api.Pym;
import com.misterblusky9.pym.api.ResizeResult;
import com.misterblusky9.pocket.client.PocketedSubLevelItemRenderer;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelData;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelSerializer;
import dev.ryanhcode.sable.util.SableNBTUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import com.simibubi.create.AllEntityTypes;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.box.PackageStyles;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class PocketCaseItem extends PackageItem {
    public static final PackageStyles.PackageStyle STYLE =
            new PackageStyles.PackageStyle("cardboard", 10, 8, 18f, false);


    private static final String TOKEN_KEY = "pocket_token";
    private static final String DIMENSION_KEY = "source_dimension";
    private static final String DETACHED_CAPTURE_KEY = "pocket_detached_capture";

    private static final String ORPHANED_KEY = "pocket_orphaned";
    private static final String ORPHANED_REASON_KEY = "pocket_orphaned_reason";
    private static final String NAME_KEY = "sublevel_name";
    private static final String LEGACY_UNNAMED = "Pocketed Contraption";
    private static final String BLOCKS_KEY = "pocket_blocks";
    private static final String BLOCK_ENTITIES_KEY = "pocket_block_entities";
    private static final String MASS_KEY = "pocket_mass";
    private static final String WELDED_BLOCKS_KEY = "pocket_welded_blocks";
    private static final String WELDED_BLOCK_ENTITIES_KEY = "pocket_welded_block_entities";
    private static final String SCALE_KEY = "pocket_scale";
    private static final String FACADE_OFFSET_KEY = "pocket_facade_offset";
    private static final String PACKED_BY_KEY = "packed_by";
    private static final String CASE_TURNS_KEY = "pocket_case_quarter_turns";
    private static final String HAT_ANCHOR_KEY = "pocket_hat_case_anchor";

    private static final String BARE_KEY = "pocket_bare";
    private static final String CONTAINER_KEY = "pocket_container";
    private static final String WELDED_KEY = "pocket_welded";
    private static final String WELDED_PAYLOAD_KEY = "payload";
    private static final String WELDED_RELATIVE_KEY = "relative";
    private static final String WELDS_KEY = "pocket_welds";
    private static final java.util.Set<String> EMPTY_BLOCKS = java.util.Set.of("minecraft:air", "minecraft:cave_air",
            "minecraft:void_air", "minecraft:structure_void");
    private static final String INTEGRITY_KEY = "pocket_integrity";
    private static final String INTEGRITY_VERSION_KEY = "version";
    private static final String INTEGRITY_BLOCKS_KEY = "blocks";
    private static final String INTEGRITY_BLOCK_ENTITIES_KEY = "block_entities";
    private static final String INTEGRITY_CHUNKS_KEY = "chunks";
    private static final String INTEGRITY_STRUCTURE_HASH_KEY = "structure_hash";
    private static final int INTEGRITY_VERSION = 2;
    private static final long STRUCTURE_HASH_OFFSET = 0xcbf29ce484222325L;
    private static final long STRUCTURE_HASH_PRIME = 0x100000001b3L;
    private static final double SAFE_CLEARANCE = 0.025D;

    private static final double REFERENCE_SHOT_MASS = 5_000.0D;
    private static final double MIN_SHOT_SPEED_FACTOR = 1.00D;
    private static final double MAX_SHOT_SPEED_FACTOR = 2.20D;

    private static final double MUZZLE_EFFICIENCY = 0.80D;

    private static final int IMPACT_TIMEOUT_TICKS = 20 * 60;
    private static final double CANNON_BLOOM_DISTANCE = 16.0D;
    public static final double POCKETABLE_SCALE = com.misterblusky9.pocket.scale.CompressionStage.SIXTEENTH.scale();

    private static final int CANNON_BLOOM_TIMEOUT_TICKS = 80;

    public PocketCaseItem(Properties properties) {
        super(properties, STYLE);
        PackageStyles.ALL_BOXES.remove(this);
        PackageStyles.STANDARD_BOXES.remove(this);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(SimpleCustomRenderer.create(this, new PocketedSubLevelItemRenderer()));
    }

    public static boolean isFilled(ItemStack stack) { return token(stack) != null; }

    public static boolean isCasePayload(CompoundTag fullTag) {
        return fullTag.contains(INTEGRITY_KEY, Tag.TAG_COMPOUND);
    }

    public static @Nullable List<CompoundTag> captureWelded(
            ServerSubLevel root,
            List<ServerSubLevel> members,
            CompoundTag fullTag,
            UUID token,
            Player feedbackPlayer
    ) {
        if (members.isEmpty()) return List.of();
        List<CompoundTag> payloads = new ArrayList<>();
        ListTag entries = new ListTag();
        for (ServerSubLevel member : members) {
            CompoundTag payload = SubLevelSerializer.toData(member, List.of()).fullTag().copy();
            markDetachedPayload(payload);
            if (prepareCapturedPayload(member, payload, token, feedbackPlayer) == null) return null;
            CompoundTag entry = new CompoundTag();
            entry.put(WELDED_PAYLOAD_KEY, payload);
            entry.put(WELDED_RELATIVE_KEY, com.misterblusky9.pym.api.Detached.savePose(
                    com.misterblusky9.pym.api.Detached.relative(root.logicalPose(), member.logicalPose())));
            entries.add(entry);
            payloads.add(payload);
        }
        java.util.Map<UUID, WeldTransfer.Member> group = new java.util.HashMap<>();
        for (ServerSubLevel part : members) group.put(part.getUniqueId(), new WeldTransfer.Member(part.getUniqueId(), Vec3i.ZERO));
        group.put(root.getUniqueId(), new WeldTransfer.Member(root.getUniqueId(), Vec3i.ZERO));
        fullTag.put(WELDED_KEY, entries);
        fullTag.put(WELDS_KEY, WeldTransfer.capture(WeldStore.get(root.getLevel()).all(), group, null));
        return payloads;
    }

    public static ListTag weldedRiders(CompoundTag fullTag) {
        ListTag riders = new ListTag();
        for (Tag tag : fullTag.getList(WELDED_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) tag;
            CompoundTag payload = entry.getCompound(WELDED_PAYLOAD_KEY);
            if (!payload.hasUUID("uuid")) continue;
            CompoundTag rider = new CompoundTag();
            rider.putUUID("uuid", payload.getUUID("uuid"));
            rider.put("plot", payload.getCompound("plot").copy());
            rider.put("relative", entry.getCompound(WELDED_RELATIVE_KEY).copy());
            riders.add(rider);
        }
        return riders;
    }

    private record MemberPlan(CompoundTag relative, CompoundTag payload, UUID stored, Vec3i delta) {}

    private static @Nullable List<MemberPlan> planMembers(
            ServerLevel serverLevel,
            ServerSubLevelContainer container,
            ServerLevel sourceLevel,
            CompoundTag fullTag,
            UUID storedRoot,
            int rootPlotX,
            int rootPlotZ,
            Vec3i rootDelta,
            UUID token
    ) {
        ListTag entries = fullTag.getList(WELDED_KEY, Tag.TAG_COMPOUND);
        if (entries.isEmpty()) return List.of();
        java.util.Set<Integer> taken = new java.util.HashSet<>();
        taken.add(container.getIndex(rootPlotX, rootPlotZ));
        java.util.Map<UUID, JointGroups.Target> identities = new java.util.HashMap<>();
        identities.put(storedRoot, new JointGroups.Target(fullTag.getUUID("uuid"), rootDelta));
        List<MemberPlan> plans = new ArrayList<>();

        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            CompoundTag payload = entry.getCompound(WELDED_PAYLOAD_KEY).copy();
            CompoundTag plot = payload.getCompound("plot");
            int sourceX = plot.getInt("plot_x");
            int sourceZ = plot.getInt("plot_z");
            int[] slot = Plots.free(container, sourceX, sourceZ, taken);
            if (slot == null) {
                PocketTrace.logger().error("[PocketTransfer] welded member plan failed token={} reason=no free plots", token);
                return null;
            }
            taken.add(container.getIndex(slot[0], slot[1]));
            Vec3i delta = Plots.delta(sourceLevel, sourceX, sourceZ, serverLevel, slot[0], slot[1]);
            rebasePlotPayload(payload, sourceLevel, serverLevel, slot[0], slot[1],
                    delta.getX(), delta.getY(), delta.getZ());

            UUID stored = payload.getUUID("uuid");
            UUID fresh = UUID.randomUUID();
            payload.putUUID("uuid", fresh);
            payload.remove("linear_velocity");
            payload.remove("angular_velocity");
            identities.put(stored, new JointGroups.Target(fresh, delta));
            plans.add(new MemberPlan(entry.getCompound(WELDED_RELATIVE_KEY), payload, stored, delta));
        }

        JointGroups.remap(fullTag, identities);
        for (MemberPlan plan : plans) JointGroups.remap(plan.payload(), identities);
        return plans;
    }

    private static void remapControlsLinks(CompoundTag fullTag, UUID storedRoot, Vec3i rootDelta,
                                           List<MemberPlan> plans) {
        java.util.Map<UUID, JointGroups.Target> identities = new java.util.HashMap<>();
        identities.put(storedRoot, new JointGroups.Target(fullTag.getUUID("uuid"), rootDelta));
        for (MemberPlan plan : plans) {
            identities.put(plan.stored(), new JointGroups.Target(plan.payload().getUUID("uuid"), plan.delta()));
        }
        ShrinkrayControlsBlockEntity.remapPayload(fullTag, identities);
        for (MemberPlan plan : plans) ShrinkrayControlsBlockEntity.remapPayload(plan.payload(), identities);
    }

    private static @Nullable List<ServerSubLevel> restoreWelded(
            ServerLevel serverLevel,
            ServerSubLevelContainer container,
            CompoundTag fullTag,
            List<MemberPlan> plans,
            ServerSubLevel root,
            UUID storedRoot,
            Vec3i rootDelta,
            double rootScale,
            UUID token
    ) {
        if (plans.isEmpty()) return List.of();
        java.util.Map<UUID, WeldTransfer.Target> identities = new java.util.HashMap<>();
        identities.put(storedRoot, new WeldTransfer.Target(root, rootDelta));
        Pose3d rootPose = new Pose3d(root.logicalPose());
        rootPose.scale().set(rootScale, rootScale, rootScale);
        List<ServerSubLevel> restored = new ArrayList<>();
        List<CompoundTag> payloads = new ArrayList<>();

        for (MemberPlan plan : plans) {
            CompoundTag payload = plan.payload();
            UUID stored = plan.stored();
            UUID fresh = payload.getUUID("uuid");
            Vec3i delta = plan.delta();
            CompoundTag plot = payload.getCompound("plot");
            if (!Plots.isFree(container, plot.getInt("plot_x"), plot.getInt("plot_z")))
                return abandonWelded(container, restored, token, "planned plot taken");

            Pose3d relative = com.misterblusky9.pym.api.Detached.loadPose(plan.relative());
            relative.position().add(rootDelta.getX(), rootDelta.getY(), rootDelta.getZ());
            Pose3d pose = com.misterblusky9.pym.api.Detached.compose(rootPose, relative);
            pose.rotationPoint().set(SableNBTUtils.readPose3d(payload.getCompound("pose")).rotationPoint());
            payload.put("pose", SableNBTUtils.writePose3d(pose));

            SubLevelData data = SubLevelSerializer.fromData(payload);
            ServerSubLevel member;
            try {
                member = data == null ? null : SubLevelSerializer.fullyLoad(serverLevel, data);
            } catch (RuntimeException exception) {
                PocketTrace.logger().error("[PocketTransfer] welded member load threw token={}", token, exception);
                member = container.getSubLevel(fresh) instanceof ServerSubLevel partial ? partial : null;
                if (member != null) restored.add(member);
                return abandonWelded(container, restored, token, "fullyLoad threw");
            }
            if (member == null) return abandonWelded(container, restored, token, "loader returned null");
            restored.add(member);

            PayloadIntegrity integrity = validateRestoredPayload(member, payload, token, 0, 0);
            if (!integrity.valid()) return abandonWelded(container, restored, token, "payload integrity");
            double scale = pose.scale().x();
            if (!Pym.resize().request(member).scaleTo(scale).immediate().submit().accepted())
                return abandonWelded(container, restored, token, "scale initialization refused");

            identities.put(stored, new WeldTransfer.Target(member, delta));
            payloads.add(payload);
        }

        for (int i = 0; i < restored.size(); i++) {
            ServerSubLevel member = restored.get(i);
            CompoundTag payload = payloads.get(i);
            com.misterblusky9.pocket.scale.PlayerSpawnScale.restoring(
                    () -> com.misterblusky9.pocket.pocket.PocketedEntities.restore(serverLevel, member, payload));
        }

        WeldTransfer.restore(serverLevel, fullTag.getList(WELDS_KEY, Tag.TAG_COMPOUND), identities, null);
        return restored;
    }

    private static @Nullable List<ServerSubLevel> abandonWelded(
            ServerSubLevelContainer container, List<ServerSubLevel> restored, UUID token, String reason) {
        PocketTrace.logger().error("[PocketTransfer] welded member restore failed token={} reason={}", token, reason);
        for (ServerSubLevel member : restored) {
            UUID id = member.getUniqueId();
            try {
                if (!member.isRemoved()) container.removeSubLevel(member,
                        dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);
                Pym.resize().discard(id);
            } catch (RuntimeException exception) {
                PocketTrace.logger().error("[PocketTransfer] welded member rollback failed token={} uuid={}",
                        token, id, exception);
            }
        }
        return null;
    }

    public static void refreshIntegrity(CompoundTag fullTag, ServerSubLevel live) {
        if (isCasePayload(fullTag)) writeIntegrityManifest(fullTag, measureStructure(live));
    }

    public static ItemStack rebuild(ServerLevel source, UUID token, CompoundTag fullTag) {
        CompoundTag manifest = fullTag.getCompound(INTEGRITY_KEY);
        ItemStack stack = createFilled(new ItemStack(ModItems.POCKETED_SUBLEVEL.get()), token, source, null, null,
                manifest.getInt(INTEGRITY_BLOCKS_KEY), manifest.getInt(INTEGRITY_BLOCK_ENTITIES_KEY), 0.0D);
        if (fullTag.contains("pose", Tag.TAG_COMPOUND))
            setPocketedScale(stack, SableNBTUtils.readPose3d(fullTag.getCompound("pose")).scale().x());
        setContainer(stack, new ItemStack(ModItems.EMPTY_BOX.get()));
        setWeldedContents(stack, fullTag);
        return stack;
    }

    public static ItemStack bare(ServerLevel source, UUID subLevel, String name, double scale) {
        ItemStack stack = createFilled(new ItemStack(ModItems.POCKETED_SUBLEVEL.get()), subLevel, source,
                name, null, 0, 0, 0.0D);
        setPocketedScale(stack, scale);
        CompoundTag tag = customTag(stack);
        tag.putBoolean(BARE_KEY, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static boolean isBare(ItemStack stack) {
        CompoundTag tag = storedTag(stack);
        return tag != null && tag.getBoolean(BARE_KEY);
    }

    public static void setWeldedContents(ItemStack stack, CompoundTag fullTag) {
        int blocks = 0;
        int blockEntities = 0;
        for (Tag entry : fullTag.getList(WELDED_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag manifest = ((CompoundTag) entry).getCompound(WELDED_PAYLOAD_KEY).getCompound(INTEGRITY_KEY);
            blocks += Math.max(0, manifest.getInt(INTEGRITY_BLOCKS_KEY));
            blockEntities += Math.max(0, manifest.getInt(INTEGRITY_BLOCK_ENTITIES_KEY));
        }
        if (blocks <= 0 && blockEntities <= 0) return;
        CompoundTag tag = customTag(stack);
        if (tag == null) return;
        tag.putInt(WELDED_BLOCKS_KEY, blocks);
        tag.putInt(WELDED_BLOCK_ENTITIES_KEY, blockEntities);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static @Nullable ItemStack duplicate(ServerLevel level, ItemStack source) {
        UUID token = token(source);
        if (token == null || payloadState(level, source) != PayloadState.AVAILABLE) return null;
        com.misterblusky9.pocket.build.CarriedBuilds.flush(token);
        ServerLevel from = BuildSites.storedIn(level, token);
        if (from == null) return null;
        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(from);
        CompoundTag copy = storage.getCopy(token);
        if (copy == null) return null;
        CompoundTag plot = copy.getCompound("plot");
        int x = plot.getInt("plot_x");
        int z = plot.getInt("plot_z");
        int[] slot = BuildSites.reserveFreePlot(from);
        if (slot == null) return null;
        Vec3i delta = Plots.delta(from, x, z, from, slot[0], slot[1]);
        rebasePlotPayload(copy, from, from, slot[0], slot[1], delta.getX(), delta.getY(), delta.getZ());
        if (CarriedBuilds.holds(token)) PlotEntities.copy(from, x, z, plot);
        copy.putUUID("uuid", UUID.randomUUID());
        UUID fresh = UUID.randomUUID();
        storage.put(fresh, copy);
        ItemStack result = source.copyWithCount(1);
        CompoundTag tag = customTag(result);
        tag.putUUID(TOKEN_KEY, fresh);
        result.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        com.misterblusky9.pocket.build.CaseStamps.stampEpoch(result, storage.epoch(fresh));
        storage.remember(fresh, result, level.registryAccess());
        return result;
    }

    public static boolean isContainer(ItemStack stack) {
        return PocketContainer.isContainer(stack);
    }

    public static ResourceLocation containerId(ItemStack stack) {
        CompoundTag tag = storedTag(stack);
        if (tag == null || !tag.contains(CONTAINER_KEY)) return null;
        return ResourceLocation.tryParse(tag.getString(CONTAINER_KEY));
    }

    public static Item containerItem(ItemStack stack) {
        return PocketContainer.of(stack).item();
    }

    public static Item savedContainer(CompoundTag data) {
        if (!data.hasUUID(TOKEN_KEY)) return null;
        return PocketContainer.byId(ResourceLocation.tryParse(data.getString(CONTAINER_KEY))).item();
    }

    public static void setContainer(ItemStack stack, ItemStack container) {
        PocketContainer packedInto = PocketContainer.byItem(container.getItem());
        if (packedInto == null) return;
        CompoundTag tag = customTag(stack);
        CompoundTag updated = tag == null ? new CompoundTag() : tag;
        updated.putString(CONTAINER_KEY, packedInto.id().toString());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(updated));
    }

    public static boolean isCannonPayload(ItemStack stack) {
        return isUnique(stack);
    }

    public static boolean isUnique(ItemStack stack) {
        return stack.getItem() instanceof PocketCaseItem && isFilled(stack);
    }

    @Override
    public String getDescriptionId() {
        return this.getOrCreateDescriptionId();
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    public static ItemStack createFilled(
            ItemStack carrier,
            UUID token,
            ServerLevel sourceLevel,
            String displayName,
            PocketRenderSnapshot snapshot,
            int blocks,
            int blockEntities,
            double mass
    ) {
        ItemStack stack = carrier.copyWithCount(1);
        CompoundTag tag = new CompoundTag();
        tag.putUUID(TOKEN_KEY, token);
        tag.putString(DIMENSION_KEY, sourceLevel.dimension().location().toString());
        PlotSources.write(tag, sourceLevel.dimension().location());
        tag.putInt(BLOCKS_KEY, blocks);
        tag.putInt(BLOCK_ENTITIES_KEY, blockEntities);
        if (Double.isFinite(mass) && mass > 0.0D) tag.putDouble(MASS_KEY, mass);
        if (displayName != null && !displayName.isBlank()) tag.putString(NAME_KEY, displayName);
        if (snapshot != null) snapshot.writeTo(tag);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static PlotContents prepareCapturedPayload(
            ServerSubLevel subLevel,
            CompoundTag fullTag,
            UUID token,
            Player feedbackPlayer
    ) {
        if (subLevel == null || fullTag == null) return null;

        PayloadStructure structure = measureStructure(subLevel);
        if (structure.blocks() > Pym.resize().shrunkBlockLimit()) {
            PocketTrace.logger().error(
                    "[PocketTransfer] capture payload rejected token={} uuid={} blocks={}/{} "
                            + "reason=hard limit backendValid=false",
                    token, subLevel.getUniqueId(), structure.blocks(), Pym.resize().shrunkBlockLimit());
            if (feedbackPlayer != null) {
                feedbackPlayer.displayClientMessage(Component.translatable(
                        "pocket.case.hard_limit", structure.blocks(), Pym.resize().shrunkBlockLimit()), true);
            }
            return null;
        }
        BlockEntityAudit audit = auditBlockEntities(subLevel, fullTag, token, "capture");
        int canonicalBlockEntities = audit.serializedEntries() - audit.orphans().size();
        boolean valid = !audit.fatal()
                && fullTag.getCompound("plot").getCompound("chunks").size() == structure.chunks()
                && canonicalBlockEntities == audit.validEntries()
                && canonicalBlockEntities == structure.blockEntities();

        if (!valid) {
            PocketTrace.logger().error(
                    "[PocketTransfer] capture payload rejected token={} uuid={} chunks={}/{} "
                            + "serializedBlockEntities={} canonicalBlockEntities={} liveBlockEntities={} "
                            + "fatal={} backendValid=false",
                    token, subLevel.getUniqueId(),
                    fullTag.getCompound("plot").getCompound("chunks").size(), structure.chunks(),
                    audit.serializedEntries(), canonicalBlockEntities, structure.blockEntities(), audit.fatal());
            if (feedbackPlayer != null) {
                feedbackPlayer.displayClientMessage(Component.translatable(
                        "pocket.case.serialization_mismatch"), true);
            }
            return null;
        }

        pruneOrphans(audit.orphans(), token, "capture", "live_source");
        writeIntegrityManifest(fullTag, structure);
        PocketTrace.debug(
                "[PocketTransfer] capture payload canonical token={} uuid={} blocks={} chunks={} "
                        + "blockEntities={} repairedOrphans={} structureHash=0x{} backendValid=true",
                token, subLevel.getUniqueId(), structure.blocks(), structure.chunks(),
                structure.blockEntities(), audit.orphans().size(), Long.toHexString(structure.structureHash()));
        return new PlotContents(structure.blocks(), structure.blockEntities(), null, null);
    }

    public static void setPocketedScale(ItemStack stack, double scale) {
        CompoundTag tag = customTag(stack);
        if (tag == null) return;
        tag.putDouble(SCALE_KEY, scale);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static double pocketedScale(ItemStack stack) {
        CompoundTag tag = storedTag(stack);
        if (tag == null || !tag.contains(SCALE_KEY, net.minecraft.nbt.Tag.TAG_ANY_NUMERIC)) return POCKETABLE_SCALE;
        double scale = tag.getDouble(SCALE_KEY);
        if (!ScaleBounds.isValid(scale)) return POCKETABLE_SCALE;
        return com.misterblusky9.pocket.scale.CompressionStage.snap(scale);
    }

    public static void setFacadeOffset(ItemStack stack, int[] offset) {
        CompoundTag tag = customTag(stack);
        if (tag == null || offset == null || offset.length != 3) return;
        tag.putIntArray(FACADE_OFFSET_KEY, offset);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static int[] facadeOffset(ItemStack stack) {
        CompoundTag tag = storedTag(stack);
        if (tag == null || !tag.contains(FACADE_OFFSET_KEY, Tag.TAG_INT_ARRAY)) return null;
        int[] offset = tag.getIntArray(FACADE_OFFSET_KEY);
        return offset.length == 3 ? offset.clone() : null;
    }

    public static int modelQuarterTurns(ItemStack stack) {
        return Math.floorMod(stack.getOrDefault(ModDataComponents.MODEL_QUARTER_TURNS.get(), 0), 4);
    }

    public static boolean isSealed(ItemStack stack) {
        return stack.has(ModDataComponents.SEAL.get());
    }

    @Nullable
    public static PocketSeal seal(ItemStack stack) {
        CaseSeal seal = caseSeal(stack);
        return seal == null ? null : seal.glue();
    }

    @Nullable
    public static CaseSeal caseSeal(ItemStack stack) {
        return stack.get(ModDataComponents.SEAL.get());
    }

    public static boolean isSealable(ItemStack stack) {
        return stack.getItem() instanceof PocketCaseItem && isFilled(stack)
                && PocketContainer.of(stack) != PocketContainer.CARDBOARD_BOX;
    }

    public static void setSeal(ItemStack stack, @Nullable CaseSeal seal) {
        if (seal == null) {
            stack.remove(ModDataComponents.SEAL.get());
        } else {
            stack.set(ModDataComponents.SEAL.get(), seal);
        }
    }

    @Nullable
    public static String sublevelName(ItemStack stack) {
        CompoundTag tag = customTag(stack);
        if (tag == null || !tag.hasUUID(TOKEN_KEY)) return null;
        String name = tag.getString(NAME_KEY);
        return name.isBlank() || name.equals(LEGACY_UNNAMED) ? null : name;
    }

    @Override
    public Component getName(ItemStack stack) {
        String name = sublevelName(stack);
        return name == null ? isBare(stack) ? Component.translatable("pocket.case.bare") : super.getName(stack) : Component.literal(name).withStyle(ChatFormatting.ITALIC);
    }

    public static void rotateModelQuarterTurn(ItemStack stack) {
        setModelQuarterTurns(stack, modelQuarterTurns(stack) + 1);
    }

    private static void setModelQuarterTurns(ItemStack stack, int quarterTurns) {
        int turns = quarterTurns & 3;
        if (turns == 0) {
            stack.remove(ModDataComponents.MODEL_QUARTER_TURNS.get());
        } else {
            stack.set(ModDataComponents.MODEL_QUARTER_TURNS.get(), turns);
        }
    }

    private static void rememberCaseTurns(ServerSubLevel subLevel, int quarterTurns) {
        CompoundTag userData = subLevel.getUserDataTag() == null ? new CompoundTag() : subLevel.getUserDataTag();
        if ((quarterTurns & 3) == 0) {
            userData.remove(CASE_TURNS_KEY);
        } else {
            userData.putInt(CASE_TURNS_KEY, quarterTurns & 3);
        }
        subLevel.setUserDataTag(userData);
    }

    public static void recallCaseTurns(ServerSubLevel subLevel, ItemStack stack) {
        CompoundTag userData = subLevel.getUserDataTag();
        if (userData != null && userData.contains(CASE_TURNS_KEY, Tag.TAG_INT)) {
            setModelQuarterTurns(stack, userData.getInt(CASE_TURNS_KEY));
        }
    }

    public static void rememberHatAnchor(ServerSubLevel build, BlockPos scaffoldOrigin) {
        var bounds = build.getPlot().getBoundingBox();
        if (bounds == null || bounds == dev.ryanhcode.sable.companion.math.BoundingBox3i.EMPTY) return;
        CompoundTag data = build.getUserDataTag() == null ? new CompoundTag() : build.getUserDataTag().copy();
        data.putIntArray(HAT_ANCHOR_KEY, new int[] {
                bounds.minX() - scaffoldOrigin.getX(),
                bounds.minY() - scaffoldOrigin.getY(),
                bounds.minZ() - scaffoldOrigin.getZ()
        });
        build.setUserDataTag(data);
    }

    public static void hatAnchor(ServerSubLevel build, int[] anchor) {
        CompoundTag data = build.getUserDataTag() == null ? new CompoundTag() : build.getUserDataTag().copy();
        data.putIntArray(HAT_ANCHOR_KEY, anchor.clone());
        build.setUserDataTag(data);
    }

    public static void copyHatAnchor(ServerSubLevel from, ServerSubLevel to) {
        CompoundTag source = from.getUserDataTag();
        if (source == null || !source.contains(HAT_ANCHOR_KEY, Tag.TAG_INT_ARRAY)) return;
        CompoundTag data = to.getUserDataTag() == null ? new CompoundTag() : to.getUserDataTag().copy();
        data.putIntArray(HAT_ANCHOR_KEY, source.getIntArray(HAT_ANCHOR_KEY));
        to.setUserDataTag(data);
    }

    public static void recallHatAnchor(ServerSubLevel build, ItemStack stack) {
        CompoundTag data = build.getUserDataTag();
        if (data == null || !data.contains(HAT_ANCHOR_KEY, Tag.TAG_INT_ARRAY)) return;
        int[] anchor = data.getIntArray(HAT_ANCHOR_KEY);
        if (anchor.length != 3) return;
        CompoundTag tag = customTag(stack);
        if (tag == null) return;
        tag.putIntArray(HAT_ANCHOR_KEY, anchor);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static BlockPos rememberedHatAnchor(SubLevel hat, int scaffoldSize, int[] standOffset,
                                               ItemStack stack, BlockPos fallback) {
        CompoundTag data = storedTag(stack);
        if (data == null || !data.contains(HAT_ANCHOR_KEY, Tag.TAG_INT_ARRAY)) return fallback;
        int[] relative = data.getIntArray(HAT_ANCHOR_KEY);
        if (relative.length != 3) return fallback;
        return BuildSites.scaffoldOrigin(hat, scaffoldSize, standOffset)
                .offset(relative[0], relative[1], relative[2]);
    }

    public static void setPackedBy(ItemStack stack, String playerName) {
        CompoundTag tag = customTag(stack);
        if (tag == null || playerName == null || playerName.isBlank()) return;
        tag.putString(PACKED_BY_KEY, playerName);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static double storedMass(ItemStack stack) {
        CompoundTag tag = customTag(stack);
        return tag == null ? 0.0D : tag.getDouble(MASS_KEY);
    }

    public static UUID token(ItemStack stack) {
        CompoundTag tag = storedTag(stack);
        return tag != null && tag.hasUUID(TOKEN_KEY) ? tag.getUUID(TOKEN_KEY) : null;
    }

    public static String sourceDimension(ItemStack stack) {
        ResourceLocation source = PlotSources.dimension(storedTag(stack), DIMENSION_KEY);
        return source == null ? "" : source.toString();
    }

    private static void updateSource(ItemStack stack, ServerLevel source) {
        CompoundTag tag = customTag(stack);
        if (tag == null) return;
        String dimension = source.dimension().location().toString();
        if (dimension.equals(tag.getString(PlotSources.DIMENSION_KEY))
                && dimension.equals(tag.getString(DIMENSION_KEY))) return;
        PlotSources.write(tag, source.dimension().location());
        tag.putString(DIMENSION_KEY, dimension);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static PocketRenderSnapshot renderSnapshot(ItemStack stack) {
        return PocketRenderSnapshot.readFrom(customTag(stack));
    }

    public static CompoundTag customTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }

    private static CompoundTag storedTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.getUnsafe();
    }

    @Override
    public void inventoryTick(
            ItemStack stack,
            Level level,
            Entity entity,
            int slotId,
            boolean isSelected
    ) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (level.isClientSide) return;

        if (!isFilled(stack)) return;

        if (!(level instanceof ServerLevel currentLevel)) return;

        if (payloadState(currentLevel, stack) == PayloadState.AVAILABLE) {
            updateSource(stack, BuildSites.storedIn(currentLevel, token(stack)));
            clearLegacyOrphan(stack);
            return;
        }
        if (entity instanceof Player player) {
            replaceHeld(player, stack, new ItemStack(containerItem(stack), stack.getCount()));
        }
    }

    private static boolean replaceHeld(Player player, ItemStack stack, ItemStack replacement) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) != stack) continue;
            inventory.setItem(i, replacement);
            inventory.setChanged();
            return true;
        }
        return false;
    }

    private static void clearLegacyOrphan(ItemStack stack) {
        CompoundTag tag = storedTag(stack);
        if (tag == null || !tag.contains(ORPHANED_KEY)) return;
        CompoundTag cleared = tag.copy();
        cleared.remove(ORPHANED_KEY);
        cleared.remove(ORPHANED_REASON_KEY);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(cleared));
    }

    private static int storedCount(ItemStack stack, String key) {
        CompoundTag tag = customTag(stack);
        return tag == null || !tag.contains(key, Tag.TAG_INT) ? 0 : Math.max(0, tag.getInt(key));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!isFilled(stack)) return super.use(level, player, hand);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) rotatePreferredYaw(stack, Math.PI * 0.5D);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        player.startUsingItem(hand);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void releaseUsing(
            ItemStack stack,
            Level level,
            LivingEntity entity,
            int remainingUseTicks
    ) {
        if (!isFilled(stack)) {
            super.releaseUsing(stack, level, entity, remainingUseTicks);
            return;
        }

        if (!(entity instanceof Player player)) return;

        int elapsed = getUseDuration(stack, entity) - remainingUseTicks;
        float velocity = PackageItem.getPackageVelocity(elapsed);
        if (velocity < 0.1F || level.isClientSide) return;

        UUID payloadToken = token(stack);
        ItemStack thrownStack = stack.copyWithCount(1);

        stack.shrink(1);
        player.getInventory().setChanged();

        level.playSound(
                null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.5F, 0.5F
        );

        Vec3 motion = entity.getLookAngle().scale(velocity * 2.0D);
        Vec3 origin = new Vec3(
                entity.getX(),
                entity.getY() + entity.getBoundingBox().getYsize() * 0.5D,
                entity.getZ()
        ).add(motion);

        ItemEntity thrown = new ItemEntity(level, origin.x, origin.y, origin.z, thrownStack);
        thrown.setDeltaMovement(motion);
        thrown.setPickUpDelay(20);
        level.addFreshEntity(thrown);

        PocketTrace.debug(
                "[PocketTransfer] route=item_throw token={} dimension={} player={} velocity={} "
                        + "entity={} packageEntity=false",
                payloadToken, level.dimension().location(), player.getScoreboardName(), velocity,
                thrown.getUUID()
        );
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player == null) return InteractionResult.PASS;
        if (!isFilled(stack)) return super.useOn(context);

        if (!player.isShiftKeyDown()) return super.useOn(context);
        SubLevel clicked = Sable.HELPER.getContaining(context.getLevel(), context.getClickedPos());
        if (com.misterblusky9.pym.api.Detached.isDetached(clicked) || com.misterblusky9.pym.api.Hosted.isHosted(clicked)) {
            if (!context.getLevel().isClientSide) fail(player, "pocket.case.not_on_hat");
            return InteractionResult.FAIL;
        }
        if (isSealed(stack)) return placeAsPackage(context);

        if (!(context.getLevel() instanceof ServerLevel serverLevel)) return InteractionResult.SUCCESS;

        return deployFromHand(
                serverLevel, player, context.getHand(), stack,
                context.getClickLocation(), context.getClickedFace()
        ) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    private InteractionResult placeAsPackage(UseOnContext context) {
        Vec3 point = context.getClickLocation();
        float height = this.style.height() / 16.0F;
        float radius = this.style.width() / 2.0F / 16.0F;
        if (context.getClickedFace() == Direction.DOWN) {
            point = point.subtract(0.0D, height + 0.25F, 0.0D);
        } else if (context.getClickedFace().getAxis().isHorizontal()) {
            point = point.add(Vec3.atLowerCornerOf(context.getClickedFace().getNormal()).scale(radius));
        }

        Level level = context.getLevel();
        AABB footprint = com.misterblusky9.pocket.scale.PlayerSpawnScale.placementBox(
                context, new AABB(point, point).inflate(radius, 0.0D, radius).expandTowards(0.0D, height, 0.0D));
        if (!level.getEntities(AllEntityTypes.PACKAGE.get(), footprint, entity -> true).isEmpty()) {
            return InteractionResult.PASS;
        }

        PackageEntity placed = new PackageEntity(level, point.x, point.y, point.z);
        placed.setBox(context.getItemInHand().copy());
        level.addFreshEntity(placed);
        context.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }

    private static void rotatePreferredYaw(ItemStack stack, double delta) {
        CompoundTag tag = customTag(stack);
        if (tag == null) return;
        PocketRenderSnapshot snapshot = PocketRenderSnapshot.readFrom(tag);
        if (snapshot == null) return;
        snapshot.withUprightYaw(snapshot.uprightYaw() + delta).writeTo(tag);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static boolean deployFromHand(
            ServerLevel level,
            Player player,
            InteractionHand hand,
            ItemStack stack,
            Vec3 click,
            Direction face
    ) {
        UUID payloadToken = token(stack);
        ServerLevel sourceLevel = sourceLevel(level, stack);

        PayloadState state = payloadState(level, stack);
        if (state != PayloadState.AVAILABLE) {
            player.setItemInHand(hand, recoveryFor(level, stack));
            player.getInventory().setChanged();
            fail(player, state == PayloadState.DEPLOYED ? "pocket.case.already_unpacked"
                    : state == PayloadState.STALE ? "pocket.case.elsewhere"
                    : "pocket.case.contents_lost");
            PocketTrace.logger().warn(
                    "[PocketTransfer] route=hand refused token={} target={} player={} reason=payload {}",
                    payloadToken, level.dimension().location(), player.getScoreboardName(), state);
            return false;
        }

        PocketTrace.debug(
                "[PocketTransfer] route=hand begin token={} target={} player={} hand={}",
                payloadToken, level.dimension().location(), player.getScoreboardName(), hand);
        Vec3 worldClick = click;
        Direction worldFace = face;
        SubLevel surface = Sable.HELPER.getContaining(level, click);
        if (surface != null) {
            var surfacePose = surface.logicalPose();
            worldClick = surfacePose.transformPosition(click);
            Vector3d normal = surfacePose.orientation().transform(new Vector3d(
                    face.getStepX(), face.getStepY(), face.getStepZ()));
            worldFace = Direction.getNearest(normal.x, normal.y, normal.z);
        }

        ServerSubLevel restored = restoreAt(
                level, stack, worldClick, worldFace, player, true, false
        );
        if (restored == null) {
            PocketTrace.logger().warn(
                    "[PocketTransfer] route=hand end token={} target={} restored=false carrierRetained={} "
                            + "backendValid=false",
                    payloadToken, level.dimension().location(), token(stack) != null);
            return false;
        }

        replaceHeldAfterDeployment(player, hand, stack);

        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            ServerLevel commitSource = sourceLevel == null ? level : sourceLevel;
            PocketedSubLevelSavedData.getOrLoad(commitSource).commitDeploy(
                    commitSource, level, payloadToken, serverPlayer);
        }

        PocketTrace.debug(
                "[PocketTransfer] route=hand end token={} target={} restored=true backendValid=true",
                payloadToken, level.dimension().location());
        return true;
    }

    public static boolean placeOnHat(ServerLevel level, ServerPlayer player, @Nullable ServerSubLevel hat, boolean locked,
                                     BlockPos anchor, net.minecraft.world.level.block.Rotation rotation,
                                     net.minecraft.world.level.block.Mirror mirror) {
        ItemStack stack = player.getMainHandItem();
        UUID token = token(stack);
        if (token == null || isSealed(stack) || hat == null || hat.getLevel() != level || !player.mayBuild() || locked
                || payloadState(level, stack) != PayloadState.AVAILABLE) return false;
        CarriedBuilds.close(token);
        ServerLevel stored = BuildSites.storedIn(level, token);
        PocketedSubLevelSavedData storage = stored == null ? null : PocketedSubLevelSavedData.getOrLoad(stored);
        CompoundTag saved = storage == null ? null : storage.getCopy(token);
        if (saved == null || !saved.hasUUID("uuid")) return false;
        if (!saved.getList(WELDED_KEY, Tag.TAG_COMPOUND).isEmpty() || !saved.getList("children", Tag.TAG_COMPOUND).isEmpty()
                || com.misterblusky9.pocket.pocket.PocketedEntities.ridesInWorld(saved)) {
            fail(player, "pocket.case.hat_too_complex.contraption");
            return false;
        }
        int sourceX = saved.getCompound("plot").getInt("plot_x");
        int sourceZ = saved.getCompound("plot").getInt("plot_z");
        ServerSubLevel build = com.misterblusky9.pym.api.Detached.open(level, saved.getUUID("uuid"), saved.getCompound("plot"), stored);
        if (build == null) {
            fail(player, "pocket.case.restore_failed_plot");
            return false;
        }
        CompoundTag held = null;
        net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate template =
                new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate();
        HatFit fit = null;
        try {
            var bounds = build.getPlot().getBoundingBox();
            if (bounds != null && bounds != dev.ryanhcode.sable.companion.math.BoundingBox3i.EMPTY) {
                BlockPos min = new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ());
                Vec3i size = new Vec3i(bounds.maxX() - bounds.minX() + 1, bounds.maxY() - bounds.minY() + 1,
                        bounds.maxZ() - bounds.minZ() + 1);
                fit = hatFit(level, hat, build, min, size, anchor, rotation, mirror);
                if (fit.inside() && (fit.overlaps().isEmpty() || player.isCreative())) {
                    com.misterblusky9.pocket.scale.PlayerSpawnScale.restoring(
                            () -> com.misterblusky9.pocket.pocket.PocketedEntities.restore(level, build, saved));
                    template.fillFromWorld(level, min, size, true, null);
                    AABB box = new AABB(min.getX(), min.getY(), min.getZ(),
                            min.getX() + size.getX(), min.getY() + size.getY(), min.getZ() + size.getZ());
                    for (net.minecraft.world.entity.Entity entity
                            : level.getEntities((net.minecraft.world.entity.Entity) null, box, found -> !(found instanceof Player)))
                        entity.discard();
                }
            }
        } finally {
            build.getPlot().kickAllEntities();
            held = com.misterblusky9.pym.api.Detached.close(build);
        }
        if (fit == null || !fit.inside()) {
            BuildSites.keepReserved(level, held, stored, sourceX, sourceZ);
            fail(player, "pocket.case.hat_blocked");
            return false;
        }
        if (!fit.overlaps().isEmpty() && !player.isCreative()) {
            BuildSites.keepReserved(level, held, stored, sourceX, sourceZ);
            fail(player, "pocket.case.hat_overlaps");
            return false;
        }
        if (held != null) BuildSites.release(level, held);
        template = withoutOverlaps(level, template, fit.overlaps());
        template.placeInWorld(level, anchor, anchor,
                new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
                        .setRotation(rotation)
                        .setMirror(mirror)
                        .addProcessor(net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor.AIR),
                level.random, 2);
        storage.remove(token);
        storage.markDeployed(token);
        replaceHeldAfterDeployment(player, InteractionHand.MAIN_HAND, stack);
        storage.commitDeploy(stored, level, token, player);
        return true;
    }

    private static HatFit hatFit(ServerLevel level, ServerSubLevel hat, ServerSubLevel build, BlockPos min, Vec3i size,
                                 BlockPos anchor, net.minecraft.world.level.block.Rotation rotation,
                                 net.minecraft.world.level.block.Mirror mirror) {
        List<BlockPos> solids = new ArrayList<>();
        for (var holder : build.getPlot().getLoadedChunks()) {
            var chunk = holder.getChunk();
            var sections = chunk.getSections();
            for (int index = 0; index < sections.length; index++) {
                if (sections[index].hasOnlyAir()) continue;
                int baseY = chunk.getSectionYFromSectionIndex(index) << 4;
                for (int y = 0; y < 16; y++)
                    for (int x = 0; x < 16; x++)
                        for (int z = 0; z < 16; z++) {
                            if (sections[index].getBlockState(x, y, z).isAir()) continue;
                            BlockPos from = new BlockPos(chunk.getPos().getBlockX(x), baseY + y, chunk.getPos().getBlockZ(z));
                            solids.add(from.subtract(min));
                        }
            }
        }
        return hatFit(level, hat, size, solids, anchor, rotation, mirror);
    }

    public record HatFit(boolean inside, List<BlockPos> overlaps) {}

    public static HatFit hatFit(Level level, SubLevel hat, Vec3i size, Iterable<BlockPos> solids, BlockPos anchor,
                                net.minecraft.world.level.block.Rotation rotation,
                                net.minecraft.world.level.block.Mirror mirror) {
        BlockPos far = onHat(new BlockPos(size.getX() - 1, size.getY() - 1, size.getZ() - 1), anchor, rotation, mirror);
        if (Sable.HELPER.getContaining(level, anchor) != hat || Sable.HELPER.getContaining(level, far) != hat
                || level.isOutsideBuildHeight(anchor) || level.isOutsideBuildHeight(far)) return new HatFit(false, List.of());
        List<BlockPos> overlaps = new ArrayList<>();
        for (BlockPos local : solids)
            if (!level.getBlockState(onHat(local, anchor, rotation, mirror)).isAir()) overlaps.add(local);
        return new HatFit(true, overlaps);
    }

    public static List<BlockPos> templateSolids(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate template) {
        CompoundTag saved = template.save(new CompoundTag());
        ListTag palette = saved.contains("palettes", Tag.TAG_LIST)
                ? saved.getList("palettes", Tag.TAG_LIST).getList(0)
                : saved.getList("palette", Tag.TAG_COMPOUND);
        ListTag blocks = saved.getList("blocks", Tag.TAG_COMPOUND);
        List<BlockPos> solids = new ArrayList<>();
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag block = blocks.getCompound(i);
            int state = block.getInt("state");
            if (state < 0 || state >= palette.size() || EMPTY_BLOCKS.contains(palette.getCompound(state).getString("Name"))) continue;
            ListTag pos = block.getList("pos", Tag.TAG_INT);
            solids.add(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)));
        }
        return solids;
    }

    public static net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate withoutOverlaps(
            Level level, net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate template,
            Collection<BlockPos> overlaps) {
        if (overlaps.isEmpty()) return template;
        java.util.Set<BlockPos> skipped = new java.util.HashSet<>(overlaps);
        CompoundTag saved = template.save(new CompoundTag());
        ListTag blocks = saved.getList("blocks", Tag.TAG_COMPOUND);
        blocks.removeIf(block -> {
            ListTag pos = ((CompoundTag) block).getList("pos", Tag.TAG_INT);
            return skipped.contains(new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2)));
        });
        net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate kept =
                new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate();
        kept.load(level.holderLookup(net.minecraft.core.registries.Registries.BLOCK), saved);
        return kept;
    }

    private static BlockPos onHat(BlockPos local, BlockPos anchor, net.minecraft.world.level.block.Rotation rotation,
                                  net.minecraft.world.level.block.Mirror mirror) {
        return net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(
                local, mirror, rotation, BlockPos.ZERO).offset(anchor);
    }

    public static boolean breakOpen(ServerLevel level, PackageEntity pocketed) {
        ItemStack box = pocketed.getBox();
        if (box == null || !(box.getItem() instanceof PocketCaseItem) || !isFilled(box) || isSealed(box)) return false;
        if (payloadState(level, box) != PayloadState.AVAILABLE) return false;

        double yaw = -Math.toRadians(pocketed.getYRot() + 90.0D + 90.0D * modelQuarterTurns(box));
        if (!deployFromBrokenPackage(level, box, pocketed.position(), yaw)) return false;
        box.remove(DataComponents.CUSTOM_DATA);
        return true;
    }

    public static boolean dropRecovery(ServerLevel level, PackageEntity pocketed) {
        ItemStack box = pocketed.getBox();
        ItemStack recovery = recoveryFor(level, box);
        box.remove(DataComponents.CUSTOM_DATA);
        if (recovery.isEmpty()) return false;
        Containers.dropItemStack(level, pocketed.getX(), pocketed.getY(), pocketed.getZ(), recovery.copyWithCount(1));
        return true;
    }

    public static boolean deployFromBrokenPackage(
            ServerLevel level,
            ItemStack stack,
            Vec3 position,
            double yaw
    ) {
        if (!isFilled(stack)) return false;
        UUID payloadToken = token(stack);
        PocketTrace.debug(
                "[PocketTransfer] route=broken_package begin token={} target={} position={}",
                payloadToken, level.dimension().location(), position);
        boolean restored = restoreAt(
                level, stack, position, Direction.UP, null, false, false, true, null, yaw) != null;
        PocketTrace.debug(
                "[PocketTransfer] route=broken_package end token={} target={} restored={} backendValid={}",
                payloadToken, level.dimension().location(), restored, restored);
        return restored;
    }

    public static boolean deployPocketedProjectile(
            ServerLevel level,
            ItemStack projectileStack,
            BlockHitResult hit
    ) {
        ServerSubLevel restored = deployFromCannon(
                level, projectileStack, hit.getLocation(), Vec3.ZERO
        );
        return restored != null;
    }

    public static ServerSubLevel deployFromCannon(
            ServerLevel level,
            ItemStack projectileStack,
            Vec3 projectilePosition,
            Vec3 projectileMotion
    ) {
        return deployFromCannon(level, projectileStack, projectilePosition, projectileMotion,
                com.misterblusky9.pocket.pocket.CannonExpansionMode.IMMEDIATE);
    }

    public static ServerSubLevel deployFromCannon(
            ServerLevel level,
            ItemStack projectileStack,
            Vec3 projectilePosition,
            Vec3 projectileMotion,
            com.misterblusky9.pocket.pocket.CannonExpansionMode mode
    ) {
        if (!isCannonPayload(projectileStack)) return null;

        double speedFactor = shotSpeedFactor(storedMass(projectileStack));

        ServerSubLevel restored = restoreAt(
                level, projectileStack, projectilePosition, Direction.UP, null, false, true, false,
                projectileMotion.lengthSqr() > 1.0E-8D ? projectileMotion.normalize() : null
        );
        if (restored == null) return null;

        dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle handle =
                dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle.of(restored);
        if (handle != null) {
            double perSecond = 20.0D * speedFactor * MUZZLE_EFFICIENCY;
            handle.addLinearAndAngularVelocity(
                    new Vector3d(
                            projectileMotion.x * perSecond,
                            projectileMotion.y * perSecond,
                            projectileMotion.z * perSecond
                    ),
                    new Vector3d()
            );
        }

        boolean inFlight = projectileMotion.lengthSqr() > 1.0E-8D;

        boolean onImpact = mode == com.misterblusky9.pocket.pocket.CannonExpansionMode.IMPACT;
        CannonReleaseSource.arm(
                level,
                restored,
                projectilePosition,
                inFlight ? CANNON_BLOOM_DISTANCE : 0.0D,
                inFlight ? (onImpact ? IMPACT_TIMEOUT_TICKS : CANNON_BLOOM_TIMEOUT_TICKS) : 1,
                mode
        );
        return restored;
    }

    private static double shotSpeedFactor(double mass) {
        if (!Double.isFinite(mass) || mass <= 0.0D) return 1.0D;
        double factor = Math.sqrt(REFERENCE_SHOT_MASS / mass);
        return Math.max(MIN_SHOT_SPEED_FACTOR, Math.min(MAX_SHOT_SPEED_FACTOR, factor));
    }

    private static Quaterniond noseAlignment(double storedFront, Vec3 aim) {
        Vector3d nose = new Vector3d(0.0D, 0.0D, 1.0D).rotateY(storedFront);

        Vector3d target = new Vector3d(aim.x, aim.y, aim.z);
        if (target.lengthSquared() < 1.0E-10D) return new Quaterniond().rotationY(-storedFront);
        target.normalize();

        return new Quaterniond().rotationTo(nose, target);
    }

    private static double facingYawFor(Player player, double storedFront) {
        Vec3 look = player.getLookAngle();
        if (look.x * look.x + look.z * look.z < 1.0E-8D) return -storedFront;

        double lookHeading = Math.atan2(look.x, look.z);
        return lookHeading - storedFront;
    }

    private static ServerSubLevel restoreAt(
            ServerLevel serverLevel,
            ItemStack stack,
            Vec3 click,
            Direction face,
            Player feedbackPlayer,
            boolean checkPlacement,
            boolean freshIdentity
    ) {
        return restoreAt(serverLevel, stack, click, face, feedbackPlayer, checkPlacement, freshIdentity, false);
    }

    private static ServerSubLevel restoreAt(
            ServerLevel serverLevel,
            ItemStack stack,
            Vec3 click,
            Direction face,
            Player feedbackPlayer,
            boolean checkPlacement,
            boolean freshIdentity,
            boolean nudgeClear
    ) {
        return restoreAt(serverLevel, stack, click, face, feedbackPlayer,
                checkPlacement, freshIdentity, nudgeClear, null);
    }

    private static ServerSubLevel restoreAt(
            ServerLevel serverLevel,
            ItemStack stack,
            Vec3 click,
            Direction face,
            Player feedbackPlayer,
            boolean checkPlacement,
            boolean freshIdentity,
            boolean nudgeClear,
            Vec3 aimDirection
    ) {
        return restoreAt(serverLevel, stack, click, face, feedbackPlayer,
                checkPlacement, freshIdentity, nudgeClear, aimDirection, null);
    }

    private static ServerSubLevel restoreAt(
            ServerLevel serverLevel,
            ItemStack stack,
            Vec3 click,
            Direction face,
            Player feedbackPlayer,
            boolean checkPlacement,
            boolean freshIdentity,
            boolean nudgeClear,
            Vec3 aimDirection,
            Double fixedYaw
    ) {
        UUID token = token(stack);
        if (token == null) return fail(feedbackPlayer, "pocket.case.empty");
        if (isSealed(stack)) return null;
        CarriedBuilds.close(token);

        PayloadBackend backend = resolvePayloadBackend(
                serverLevel, token, sourceDimension(stack), feedbackPlayer);
        if (backend == null) return null;

        CompoundTag fullTag = backend.fullTag();
        PlotTransfer transfer = preparePlotTransfer(serverLevel, backend, fullTag, token, feedbackPlayer);
        if (transfer == null) return null;

        if (backend.crossDimension()
                || transfer.deltaBlocksX() != 0
                || transfer.deltaBlocksY() != 0
                || transfer.deltaBlocksZ() != 0) {
            RebaseStats stats = rebasePlotPayload(
                    fullTag, backend.sourceLevel(), serverLevel,
                    transfer.destinationPlotX(), transfer.destinationPlotZ(),
                    transfer.deltaBlocksX(), transfer.deltaBlocksY(), transfer.deltaBlocksZ());
            PocketTrace.debug(
                    "[PocketTransfer] rebase token={} source={} target={} plot=({},{})->({},{}) "
                            + "delta=({}, {}, {}) blockEntities={} ticks={} entities={}",
                    token,
                    backend.sourceLevel().dimension().location(), serverLevel.dimension().location(),
                    backend.sourcePlotX(), backend.sourcePlotZ(),
                    transfer.destinationPlotX(), transfer.destinationPlotZ(),
                    transfer.deltaBlocksX(), transfer.deltaBlocksY(), transfer.deltaBlocksZ(),
                    stats.blockEntities(), stats.ticks(), stats.entities());
        }

        ServerSubLevelContainer destinationContainer = SubLevelContainer.getContainer(serverLevel);
        if (destinationContainer == null) {
            PocketTrace.logger().error(
                    "[PocketTransfer] invalid target backend token={} dimension={} reason=no Sable container",
                    token, serverLevel.dimension().location());
            return fail(feedbackPlayer, "pocket.case.destination_backend_unavailable");
        }

        UUID storedIdentity = fullTag.getUUID("uuid");
        boolean identityCollision = destinationContainer.getSubLevel(storedIdentity) != null;
        boolean replaceIdentity = freshIdentity || backend.crossDimension() || identityCollision;
        if (replaceIdentity) {
            UUID replacement = UUID.randomUUID();
            PocketTrace.logger().warn(
                    "[PocketTransfer] replacing destination identity token={} old={} new={} "
                            + "freshRequested={} crossDimension={} collision={}",
                    token, storedIdentity, replacement, freshIdentity, backend.crossDimension(), identityCollision);
            fullTag.putUUID("uuid", replacement);
        }

        Vec3i rootDelta = new Vec3i(transfer.deltaBlocksX(), transfer.deltaBlocksY(), transfer.deltaBlocksZ());
        List<MemberPlan> memberPlans = planMembers(serverLevel, destinationContainer, backend.sourceLevel(),
                fullTag, storedIdentity, transfer.destinationPlotX(), transfer.destinationPlotZ(), rootDelta, token);
        if (memberPlans == null) return fail(feedbackPlayer, "pocket.case.no_free_plots");
        remapControlsLinks(fullTag, storedIdentity, rootDelta, memberPlans);

        boolean drainsBeforeLoad = serverLevel.dimensionType().ultraWarm()
                && fullTag.contains(INTEGRITY_KEY, Tag.TAG_COMPOUND);
        NetherEvaporation.Drained drained = drainsBeforeLoad
                ? NetherEvaporation.drainPayload(serverLevel, fullTag)
                : null;
        if (drained != null && drained.changed() > 0) remeasureDrainedPayload(fullTag);

        SubLevelData original = SubLevelSerializer.fromData(fullTag);
        if (original == null) return fail(feedbackPlayer, "pocket.case.payload_invalid");

        fullTag.remove("linear_velocity");
        fullTag.remove("angular_velocity");

        PocketRenderSnapshot snapshot = renderSnapshot(stack);
        Pose3d pose = new Pose3d(original.pose());

        double storedFront = snapshot != null && snapshot.hasPlacementGeometry()
                ? snapshot.uprightYaw() : 0.0D;
        if (aimDirection != null) {
            pose.orientation().set(noseAlignment(storedFront, aimDirection));
        } else if (fixedYaw != null) {
            pose.orientation().set(new Quaterniond().rotationY(fixedYaw));
        } else {
            double placementYaw = feedbackPlayer != null
                    ? facingYawFor(feedbackPlayer, storedFront)
                    : storedFront;
            pose.orientation().set(new Quaterniond().rotationY(placementYaw));
        }
        double pocketedScale = pocketedScale(stack);
        pose.scale().set(pocketedScale, pocketedScale, pocketedScale);

        PlacementExtents extents = placementExtents(snapshot, original, pose, pocketedScale);
        Vector3d newPosition = checkPlacement
                ? safePosition(click, face, extents)
                : new Vector3d(click.x - extents.centerX(), click.y - extents.centerY(), click.z - extents.centerZ());

        if (nudgeClear) {
            newPosition = DeploymentClearance.resolve(
                    serverLevel,
                    newPosition,
                    new Vector3d(extents.minX(), extents.minY(), extents.minZ()),
                    new Vector3d(extents.maxX(), extents.maxY(), extents.maxZ()));
        }

        AABB candidate = new AABB(
                newPosition.x + extents.minX(), newPosition.y + extents.minY(), newPosition.z + extents.minZ(),
                newPosition.x + extents.maxX(), newPosition.y + extents.maxY(), newPosition.z + extents.maxZ()
        );

        if (checkPlacement && !placementClear(serverLevel, candidate)) {
            return fail(feedbackPlayer, "pocket.case.deployment_blocked");
        }

        pose.position().set(newPosition);
        fullTag.put("pose", SableNBTUtils.writePose3d(pose));
        fullTag.put("world_bounds", SableNBTUtils.writeBoundingBox(new BoundingBox3d(
                candidate.minX, candidate.minY, candidate.minZ,
                candidate.maxX, candidate.maxY, candidate.maxZ
        )));

        SubLevelData positioned = SubLevelSerializer.fromData(fullTag);
        if (positioned == null) return fail(feedbackPlayer, "pocket.case.prepare_failed");

        ServerSubLevel restored;
        PocketTrace.debug(
                "[PocketTransfer] load begin token={} source={} target={} destinationPlot=({}, {}) uuid={}",
                token, backend.sourceLevel().dimension().location(), serverLevel.dimension().location(),
                transfer.destinationPlotX(), transfer.destinationPlotZ(), positioned.uuid());
        try {
            restored = SubLevelSerializer.fullyLoad(serverLevel, positioned);
        } catch (RuntimeException exception) {
            rollbackDestination(serverLevel, destinationContainer, transfer, positioned.uuid(), token,
                    "fullyLoad threw", exception);
            return fail(feedbackPlayer, "pocket.case.restore_failed_dimension");
        }
        if (restored == null) {
            rollbackDestination(serverLevel, destinationContainer, transfer, positioned.uuid(), token,
                    "loader returned null", null);
            return fail(feedbackPlayer, "pocket.case.restore_failed_plot");
        }

        int destinationIndex = destinationContainer.getIndex(
                transfer.destinationPlotX(), transfer.destinationPlotZ());
        boolean identityRegistered = destinationContainer.getSubLevel(restored.getUniqueId()) == restored;
        boolean plotRegistered = destinationContainer.getSubLevel(
                transfer.destinationPlotX(), transfer.destinationPlotZ()) == restored;
        boolean destinationReserved = destinationContainer.getOccupancy().get(destinationIndex);
        boolean chunksLoaded = !restored.getPlot().getLoadedChunks().isEmpty();
        boolean destinationValid = identityRegistered && plotRegistered
                && destinationReserved && chunksLoaded;
        PocketTrace.debug(
                "[PocketTransfer] load validation token={} target={} destinationPlot=({}, {}) uuid={} "
                        + "identityRegistered={} plotRegistered={} reserved={} chunksLoaded={} backendValid={}",
                token, serverLevel.dimension().location(),
                transfer.destinationPlotX(), transfer.destinationPlotZ(), restored.getUniqueId(),
                identityRegistered, plotRegistered, destinationReserved, chunksLoaded, destinationValid);
        if (!destinationValid) {
            rollbackDestination(serverLevel, destinationContainer, transfer, positioned.uuid(), token,
                    "backend registration validation failed", null);
            return fail(feedbackPlayer, "pocket.case.destination_rejected");
        }

        PayloadIntegrity integrity = validateRestoredPayload(
                restored,
                fullTag,
                token,
                storedCount(stack, BLOCKS_KEY),
                storedCount(stack, BLOCK_ENTITIES_KEY));
        PocketTrace.debug(
                "[PocketTransfer] payload validation token={} target={} expectedChunks={} loadedChunks={} "
                        + "serializedBlockEntities={} canonicalBlockEntities={} validBlockEntities={} "
                        + "expectedBlocks={} restoredBlocks={} repairedOrphans={} proof={} backendValid={}",
                token, serverLevel.dimension().location(), integrity.expectedChunks(), integrity.loadedChunks(),
                integrity.serializedBlockEntities(), integrity.canonicalBlockEntities(),
                integrity.validBlockEntities(), integrity.expectedBlocks(), integrity.restoredBlocks(),
                integrity.repairedOrphans(), integrity.proof(), integrity.valid());
        if (!integrity.valid()) {
            rollbackDestination(serverLevel, destinationContainer, transfer, positioned.uuid(), token,
                    "payload integrity validation failed", null);
            return fail(feedbackPlayer, "pocket.case.destination_incomplete");
        }

        try {
            ResizeResult restoredScale =
                    Pym.resize().request(restored).scaleTo(pocketedScale).immediate().submit();
            if (!restoredScale.accepted()) {
                rollbackDestination(serverLevel, destinationContainer, transfer, positioned.uuid(), token,
                        "scale initialization refused: " + restoredScale.describe(), null);
                return fail(feedbackPlayer, "pocket.case.resize_failed");
            }

            if (checkPlacement) {
                for (var actor : restored.getPlot().getBlockEntityActors()) {
                }
            }
        } catch (RuntimeException exception) {
            rollbackDestination(serverLevel, destinationContainer, transfer, positioned.uuid(), token,
                    "scale initialization failed", exception);
            return fail(feedbackPlayer, "pocket.case.init_failed");
        }

        List<ServerSubLevel> welded = restoreWelded(serverLevel, destinationContainer,
                fullTag, memberPlans, restored, storedIdentity, rootDelta, pocketedScale, token);
        if (welded == null) {
            rollbackDestination(serverLevel, destinationContainer, transfer, positioned.uuid(), token,
                    "welded member restore failed", null);
            return fail(feedbackPlayer, "pocket.case.welded_restore_failed");
        }

        com.misterblusky9.pocket.scale.PlayerSpawnScale.restoring(
                () -> com.misterblusky9.pocket.pocket.PocketedEntities.restore(serverLevel, restored, fullTag));
        rememberCaseTurns(restored, modelQuarterTurns(stack));

        backend.storage().remove(token);
        backend.storage().markDeployed(token);
        PocketTrace.debug(
                "[PocketTransfer] commit token={} source={} target={} payloadRemoved=true "
                        + "legacyReservation={} backendValid=true",
                token, backend.sourceLevel().dimension().location(), serverLevel.dimension().location(),
                backend.legacyReservation());

        try {
            if (drained == null) {
                NetherEvaporation.apply(serverLevel, restored);
            } else if (drained.changed() > 0) {
                NetherEvaporation.playEffects(serverLevel, restored, drained);
            }
        } catch (RuntimeException exception) {
            PocketTrace.logger().error(
                    "[PocketTransfer] nether evaporation failed token={} target={} - craft deployed unchanged",
                    token, serverLevel.dimension().location(), exception);
        }
        return restored;
    }

    private static ServerLevel sourceLevel(ServerLevel targetLevel, ItemStack stack) {
        UUID token = token(stack);
        ServerLevel stored = token == null ? null : BuildSites.storedIn(targetLevel, token);
        return stored != null ? stored : PlotSources.resolve(targetLevel,
                PlotSources.dimension(storedTag(stack), DIMENSION_KEY));
    }

    public static void markDetachedPayload(CompoundTag fullTag) {
        if (fullTag != null) fullTag.putBoolean(DETACHED_CAPTURE_KEY, true);
    }

    private static PayloadBackend resolvePayloadBackend(
            ServerLevel targetLevel,
            UUID token,
            String sourceDimension,
            Player feedbackPlayer
    ) {
        ServerLevel actual = BuildSites.storedIn(targetLevel, token);
        ResourceLocation sourceId = actual != null ? actual.dimension().location()
                : ResourceLocation.tryParse(sourceDimension);
        if (sourceId == null) {
            PocketTrace.logger().error(
                    "[PocketTransfer] invalid source backend token={} sourceDimension={} reason=invalid id",
                    token, sourceDimension);
            fail(feedbackPlayer, "pocket.case.invalid_source_dimension");
            return null;
        }

        ResourceKey<Level> sourceKey = ResourceKey.create(Registries.DIMENSION, sourceId);
        ServerLevel sourceLevel = targetLevel.getServer().getLevel(sourceKey);
        if (sourceLevel == null) {
            PocketTrace.logger().error(
                    "[PocketTransfer] invalid source backend token={} sourceDimension={} reason=dimension unavailable",
                    token, sourceId);
            fail(feedbackPlayer, "pocket.case.source_dimension_unavailable");
            return null;
        }

        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(sourceLevel);
        CompoundTag fullTag = storage.getCopy(token);
        if (fullTag == null) {
            PocketTrace.logger().error(
                    "[PocketTransfer] invalid source backend token={} sourceDimension={} reason=payload missing",
                    token, sourceId);
            fail(feedbackPlayer, "pocket.case.payload_missing");
            return null;
        }

        CompoundTag plotTag = fullTag.getCompound("plot");
        if (!plotTag.contains("plot_x", Tag.TAG_INT) || !plotTag.contains("plot_z", Tag.TAG_INT)) {
            PocketTrace.logger().error(
                    "[PocketTransfer] invalid source backend token={} sourceDimension={} reason=plot coordinates missing",
                    token, sourceId);
            fail(feedbackPlayer, "pocket.case.plot_metadata_invalid");
            return null;
        }

        int sourcePlotX = plotTag.getInt("plot_x");
        int sourcePlotZ = plotTag.getInt("plot_z");
        ServerSubLevelContainer sourceContainer = SubLevelContainer.getContainer(sourceLevel);
        if (sourceContainer == null) {
            PocketTrace.logger().error(
                    "[PocketTransfer] invalid source backend token={} sourceDimension={} reason=no Sable container",
                    token, sourceId);
            fail(feedbackPlayer, "pocket.case.source_backend_unavailable");
            return null;
        }

        boolean inBounds = Plots.inBounds(sourceContainer, sourcePlotX, sourcePlotZ);
        boolean occupied = inBounds
                && sourceContainer.getOccupancy().get(sourceContainer.getIndex(sourcePlotX, sourcePlotZ));
        boolean live = inBounds && sourceContainer.getSubLevel(sourcePlotX, sourcePlotZ) != null;
        boolean legacyReservation = !fullTag.getBoolean(DETACHED_CAPTURE_KEY) && occupied && !live;
        PocketTrace.debug(
                "[PocketTransfer] source validation token={} source={} target={} payload=true plot=({}, {}) "
                        + "inBounds={} occupied={} live={} legacyReservation={} backendValid={}",
                token, sourceId, targetLevel.dimension().location(), sourcePlotX, sourcePlotZ,
                inBounds, occupied, live, legacyReservation, inBounds);

        if (!inBounds) {
            fail(feedbackPlayer, "pocket.case.plot_outside_backend");
            return null;
        }

        if (live) {
            PocketTrace.logger().warn(
                    "[PocketTransfer] source plot occupied token={} source={} plot=({}, {}) - restoring "
                            + "to a free plot instead. A craft is present where this payload was "
                            + "captured, which means a capture's removal was never saved; the payload "
                            + "is authoritative and is being recovered.",
                    token, sourceId, sourcePlotX, sourcePlotZ);
        }

        return new PayloadBackend(
                sourceLevel, sourceContainer, storage, fullTag, sourcePlotX, sourcePlotZ,
                !sourceLevel.dimension().equals(targetLevel.dimension()), legacyReservation);
    }

    private static PlotTransfer preparePlotTransfer(
            ServerLevel targetLevel,
            PayloadBackend backend,
            CompoundTag fullTag,
            UUID token,
            Player feedbackPlayer
    ) {
        ServerSubLevelContainer sourceContainer = backend.sourceContainer();
        ServerSubLevelContainer targetContainer = SubLevelContainer.getContainer(targetLevel);
        if (sourceContainer == null || targetContainer == null) {
            PocketTrace.logger().error(
                    "[PocketTransfer] invalid backend token={} sourceContainer={} targetContainer={}",
                    token, sourceContainer != null, targetContainer != null);
            fail(feedbackPlayer, "A sublevel backend is unavailable.");
            return null;
        }

        int serializedLogSize = fullTag.getCompound("plot").getInt("log_size");
        boolean compatible = serializedLogSize == sourceContainer.getLogPlotSize()
                && serializedLogSize == targetContainer.getLogPlotSize();
        if (!compatible) {
            PocketTrace.logger().error(
                    "[PocketTransfer] incompatible backends token={} serializedLogSize={} sourceLogSize={} "
                            + "targetLogSize={}",
                    token, serializedLogSize, sourceContainer.getLogPlotSize(), targetContainer.getLogPlotSize());
            fail(feedbackPlayer, "pocket.case.backends_incompatible");
            return null;
        }

        int[] destination = Plots.free(targetContainer, backend.sourcePlotX(), backend.sourcePlotZ());
        if (destination == null) {
            PocketTrace.logger().error(
                    "[PocketTransfer] invalid target backend token={} target={} reason=no free plots",
                    token, targetLevel.dimension().location());
            fail(feedbackPlayer, "pocket.case.no_free_plots");
            return null;
        }
        int destinationX = destination[0];
        int destinationZ = destination[1];
        boolean originalAvailable = destinationX == backend.sourcePlotX() && destinationZ == backend.sourcePlotZ();
        Vec3i delta = Plots.delta(backend.sourceLevel(), backend.sourcePlotX(), backend.sourcePlotZ(),
                targetLevel, destinationX, destinationZ);
        int deltaX = delta.getX();
        int deltaY = delta.getY();
        int deltaZ = delta.getZ();

        PocketTrace.debug(
                "[PocketTransfer] target validation token={} target={} preferredPlot=({}, {}) "
                        + "preferredAvailable={} destinationPlot=({}, {}) deltaY={} "
                        + "rebaseRequired={} backendValid=true",
                token, targetLevel.dimension().location(), backend.sourcePlotX(), backend.sourcePlotZ(),
                originalAvailable, destinationX, destinationZ, deltaY,
                deltaX != 0 || deltaY != 0 || deltaZ != 0);
        return new PlotTransfer(destinationX, destinationZ, deltaX, deltaY, deltaZ);
    }

    private static RebaseStats rebasePlotPayload(
            CompoundTag fullTag,
            ServerLevel sourceLevel,
            ServerLevel targetLevel,
            int destinationPlotX,
            int destinationPlotZ,
            int deltaX,
            int deltaY,
            int deltaZ
    ) {
        int[] shifted = Plots.rebase(fullTag.getCompound("plot"), sourceLevel, targetLevel,
                destinationPlotX, destinationPlotZ);

        Pose3d storedPose = SableNBTUtils.readPose3d(fullTag.getCompound("pose"));
        storedPose.rotationPoint().add(deltaX, deltaY, deltaZ);
        fullTag.put("pose", SableNBTUtils.writePose3d(storedPose));

        int entities = com.misterblusky9.pocket.pocket.PocketedEntities
                .rebase(fullTag, deltaX, deltaY, deltaZ);
        return new RebaseStats(shifted[0], shifted[1], entities);
    }

    private static PayloadIntegrity validateRestoredPayload(
            ServerSubLevel restored,
            CompoundTag fullTag,
            UUID token,
            int carrierBlocks,
            int carrierBlockEntities
    ) {
        CompoundTag chunks = fullTag.getCompound("plot").getCompound("chunks");
        int expectedChunks = chunks.size();
        int loadedChunks = restored.getPlot().getLoadedChunks().size();
        PayloadStructure structure = measureStructure(restored);
        BlockEntityAudit audit = auditBlockEntities(restored, fullTag, token, "restore");
        int canonicalBlockEntities = audit.serializedEntries() - audit.orphans().size();

        boolean manifestPresent = fullTag.contains(INTEGRITY_KEY, Tag.TAG_COMPOUND);
        CompoundTag manifest = fullTag.getCompound(INTEGRITY_KEY);
        boolean manifestSupported = manifestPresent
                && manifest.getInt(INTEGRITY_VERSION_KEY) == INTEGRITY_VERSION
                && manifest.contains(INTEGRITY_BLOCKS_KEY, Tag.TAG_INT)
                && manifest.contains(INTEGRITY_BLOCK_ENTITIES_KEY, Tag.TAG_INT)
                && manifest.contains(INTEGRITY_CHUNKS_KEY, Tag.TAG_INT)
                && manifest.contains(INTEGRITY_STRUCTURE_HASH_KEY, Tag.TAG_LONG);

        int expectedBlocks = manifestSupported
                ? manifest.getInt(INTEGRITY_BLOCKS_KEY) : carrierBlocks;
        int expectedHostBlockEntities = manifestSupported
                ? manifest.getInt(INTEGRITY_BLOCK_ENTITIES_KEY) : carrierBlockEntities;

        boolean commonStructureMatches = expectedChunks == loadedChunks
                && expectedChunks == structure.chunks()
                && (expectedBlocks <= 0 || expectedBlocks == structure.blocks())
                && (expectedHostBlockEntities <= 0
                        || expectedHostBlockEntities == structure.blockEntities());
        boolean manifestMatches = manifestSupported
                && commonStructureMatches
                && manifest.getInt(INTEGRITY_CHUNKS_KEY) == structure.chunks()
                && manifest.getLong(INTEGRITY_STRUCTURE_HASH_KEY) == structure.structureHash();
        boolean legacyCountsMatch = !manifestPresent
                && carrierBlocks > 0
                && carrierBlockEntities > 0
                && commonStructureMatches;
        boolean repairProved = audit.orphans().isEmpty() || manifestMatches || legacyCountsMatch;
        boolean canonicalCountsMatch = canonicalBlockEntities == audit.validEntries()
                && (expectedHostBlockEntities <= 0
                        || canonicalBlockEntities == expectedHostBlockEntities);

        boolean valid = !audit.fatal()
                && (!manifestPresent || manifestSupported)
                && (!manifestPresent || manifestMatches)
                && commonStructureMatches
                && canonicalCountsMatch
                && repairProved;
        String proof = manifestPresent
                ? manifestMatches ? "manifest_hash" : "manifest_mismatch"
                : legacyCountsMatch ? "legacy_counts"
                : audit.orphans().isEmpty() ? "not_needed"
                : "none";

        if (valid && !audit.orphans().isEmpty()) {
            pruneOrphans(audit.orphans(), token, "restore", proof);
        } else if (!valid && !audit.orphans().isEmpty()) {
            PocketTrace.logger().error(
                    "[PocketTransfer] orphan repair refused token={} candidates={} proof={} "
                            + "expectedBlocks={} restoredBlocks={} expectedBlockEntities={} "
                            + "restoredHostBlockEntities={} structureHash=0x{} backendValid=false",
                    token, audit.orphans().size(), proof,
                    expectedBlocks, structure.blocks(), expectedHostBlockEntities,
                    structure.blockEntities(), Long.toHexString(structure.structureHash()));
        }

        return new PayloadIntegrity(
                expectedChunks,
                loadedChunks,
                audit.serializedEntries(),
                canonicalBlockEntities,
                audit.validEntries(),
                valid ? audit.orphans().size() : 0,
                expectedBlocks,
                structure.blocks(),
                proof,
                valid);
    }

    private static BlockEntityAudit auditBlockEntities(
            ServerSubLevel subLevel,
            CompoundTag fullTag,
            UUID token,
            String route
    ) {
        CompoundTag chunks = fullTag.getCompound("plot").getCompound("chunks");
        List<OrphanBlockEntityTag> orphans = new ArrayList<>();
        int serializedEntries = 0;
        int validEntries = 0;
        boolean fatal = false;

        for (String chunkKey : chunks.getAllKeys()) {
            ListTag entries = chunks.getCompound(chunkKey)
                    .getList("block_entities", Tag.TAG_COMPOUND);
            for (int i = 0; i < entries.size(); i++) {
                serializedEntries++;
                CompoundTag entry = entries.getCompound(i);
                if (!entry.contains("x", Tag.TAG_ANY_NUMERIC)
                        || !entry.contains("y", Tag.TAG_ANY_NUMERIC)
                        || !entry.contains("z", Tag.TAG_ANY_NUMERIC)) {
                    fatal = true;
                    PocketTrace.logger().error(
                            "[PocketTransfer] payload block entity fatal token={} route={} chunk={} "
                                    + "index={} reason=position missing",
                            token, route, chunkKey, i);
                    continue;
                }

                BlockPos position = new BlockPos(
                        entry.getInt("x"), entry.getInt("y"), entry.getInt("z"));
                try {
                    ChunkPos localChunk = subLevel.getPlot().toLocal(new ChunkPos(position));
                    long serializedChunk = Long.parseLong(chunkKey);
                    var loadedChunk = subLevel.getPlot().getChunk(localChunk);
                    if (serializedChunk != localChunk.toLong() || loadedChunk == null) {
                        fatal = true;
                        PocketTrace.logger().error(
                                "[PocketTransfer] payload block entity fatal token={} route={} chunk={} pos={} "
                                        + "localChunk={} chunkLoaded={} reason=chunk mapping mismatch",
                                token, route, chunkKey, position, localChunk, loadedChunk != null);
                        continue;
                    }

                    var state = loadedChunk.getBlockState(position);
                    var actual = loadedChunk.getBlockEntity(position);
                    String expectedId = entry.getString("id");
                    ResourceLocation actualId = actual == null ? null
                            : BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(actual.getType());
                    boolean idMatches = expectedId.isEmpty()
                            || actualId != null && expectedId.equals(actualId.toString());

                    boolean vacant = state.isAir() && !state.hasBlockEntity();
                    if (vacant && actual == null) {
                        orphans.add(new OrphanBlockEntityTag(
                                entries, i, chunkKey, position, expectedId));
                        PocketTrace.debugWarn(
                                "[PocketTransfer] payload block entity repair candidate token={} route={} "
                                        + "chunk={} pos={} expectedId={} hostBlock=minecraft:air "
                                        + "reason=impossible orphan",
                                token, route, chunkKey, position, expectedId);
                        continue;
                    }

                    if (vacant || actual == null || !idMatches) {
                        fatal = true;
                        PocketTrace.logger().error(
                                "[PocketTransfer] payload block entity fatal token={} route={} chunk={} pos={} "
                                        + "expectedId={} actualId={} hostBlock={} reason={}",
                                token, route, chunkKey, position, expectedId, actualId,
                                BuiltInRegistries.BLOCK.getKey(state.getBlock()),
                                vacant ? "air host still has an instance"
                                        : actual == null ? "instance missing" : "type mismatch");
                        continue;
                    }
                    validEntries++;
                } catch (RuntimeException exception) {
                    fatal = true;
                    PocketTrace.logger().error(
                            "[PocketTransfer] payload block entity audit threw token={} route={} chunk={} pos={}",
                            token, route, chunkKey, position, exception);
                }
            }
        }

        return new BlockEntityAudit(serializedEntries, validEntries, fatal, orphans);
    }

    private static void pruneOrphans(
            List<OrphanBlockEntityTag> orphans,
            UUID token,
            String route,
            String proof
    ) {
        for (int i = orphans.size() - 1; i >= 0; i--) {
            OrphanBlockEntityTag orphan = orphans.get(i);
            orphan.owner().remove(orphan.index());
            PocketTrace.debugWarn(
                    "[PocketTransfer] payload block entity canonicalized token={} route={} chunk={} "
                            + "pos={} expectedId={} proof={} action=removed_impossible_tag",
                    token, route, orphan.chunkKey(), orphan.position(), orphan.expectedId(), proof);
        }
    }

    private static void writeIntegrityManifest(
            CompoundTag fullTag,
            PayloadStructure structure
    ) {
        CompoundTag manifest = new CompoundTag();
        manifest.putInt(INTEGRITY_VERSION_KEY, INTEGRITY_VERSION);
        manifest.putInt(INTEGRITY_BLOCKS_KEY, structure.blocks());
        manifest.putInt(INTEGRITY_BLOCK_ENTITIES_KEY, structure.blockEntities());
        manifest.putInt(INTEGRITY_CHUNKS_KEY, structure.chunks());
        manifest.putLong(INTEGRITY_STRUCTURE_HASH_KEY, structure.structureHash());
        fullTag.put(INTEGRITY_KEY, manifest);
    }

    @Nullable
    public static Evaporated evaporateStoredPayload(ServerLevel level, ItemStack stack) {
        if (!isFilled(stack) || isSealed(stack) || payloadState(level, stack) != PayloadState.AVAILABLE) return null;
        ServerLevel sourceLevel = sourceLevel(level, stack);
        if (sourceLevel == null) return null;

        UUID token = token(stack);
        CarriedBuilds.close(token);
        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(sourceLevel);
        CompoundTag fullTag = storage.getCopy(token);
        if (fullTag == null) return null;

        NetherEvaporation.Drained drained = NetherEvaporation.drainPayload(level, fullTag);
        if (drained.changed() == 0) return null;

        PayloadStructure structure = remeasureDrainedPayload(fullTag);
        storage.put(token, fullTag);

        ItemStack drainedStack = stack.copy();
        CompoundTag tag = customTag(drainedStack);
        tag.putInt(BLOCKS_KEY, structure.blocks());
        PocketRenderSnapshot snapshot = PocketRenderSnapshot.readFrom(tag);
        if (snapshot != null) snapshot.evaporated(level).writeTo(tag);
        drainedStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

        PocketTrace.debug(
                "[PocketTransfer] payload evaporated token={} changed={} water={} blocks={}",
                token, drained.changed(), drained.water(), structure.blocks());
        return new Evaporated(drainedStack, drained.water());
    }

    public record Evaporated(ItemStack stack, boolean water) {}

    private static PayloadStructure remeasureDrainedPayload(CompoundTag fullTag) {
        PayloadStructure structure = measureStoredStructure(fullTag);
        if (fullTag.contains(INTEGRITY_KEY, Tag.TAG_COMPOUND)) {
            writeIntegrityManifest(fullTag, new PayloadStructure(structure.blocks(),
                    fullTag.getCompound(INTEGRITY_KEY).getInt(INTEGRITY_BLOCK_ENTITIES_KEY),
                    structure.chunks(), structure.structureHash()));
        }
        return structure;
    }

    private static PayloadStructure measureStoredStructure(CompoundTag fullTag) {
        CompoundTag chunks = fullTag.getCompound("plot").getCompound("chunks");
        List<Long> chunkKeys = new ArrayList<>();
        for (String key : chunks.getAllKeys()) chunkKeys.add(Long.parseLong(key));
        chunkKeys.sort(Comparator.naturalOrder());

        List<StoredSection> sections = new ArrayList<>();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (long chunkKey : chunkKeys) {
            ChunkPos chunkPos = new ChunkPos(chunkKey);
            CompoundTag sectionTags = chunks.getCompound(Long.toString(chunkKey)).getCompound("sections");
            List<Integer> indices = new ArrayList<>();
            for (String key : sectionTags.getAllKeys()) indices.add(Integer.parseInt(key));
            indices.sort(Comparator.naturalOrder());

            for (int index : indices) {
                var states = NetherEvaporation.readStates(sectionTags.getCompound(Integer.toString(index)));
                if (states == null) continue;
                StoredSection section = new StoredSection(chunkPos.getMinBlockX(), index << 4,
                        chunkPos.getMinBlockZ(), states);
                sections.add(section);
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    if (states.get(x, y, z).isAir()) continue;
                    minX = Math.min(minX, section.x() + x); maxX = Math.max(maxX, section.x() + x);
                    minY = Math.min(minY, section.y() + y); maxY = Math.max(maxY, section.y() + y);
                    minZ = Math.min(minZ, section.z() + z); maxZ = Math.max(maxZ, section.z() + z);
                }
            }
        }

        int blocks = 0;
        long hash = STRUCTURE_HASH_OFFSET;
        if (minX <= maxX) {
            hash = hashStructure(hash, maxX - minX + 1);
            hash = hashStructure(hash, maxY - minY + 1);
            hash = hashStructure(hash, maxZ - minZ + 1);
        }
        for (StoredSection section : sections) {
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState state = section.states().get(x, y, z);
                if (state.isAir()) continue;
                blocks++;
                hash = hashStructure(hash, section.x() + x - minX);
                hash = hashStructure(hash, section.y() + y - minY);
                hash = hashStructure(hash, section.z() + z - minZ);
                hash = hashBlockState(hash, state);
            }
        }
        return new PayloadStructure(blocks, 0, chunks.size(), hash);
    }

    private record StoredSection(int x, int y, int z,
                                 net.minecraft.world.level.chunk.PalettedContainer<BlockState> states) {}

    private static PayloadStructure measureStructure(ServerSubLevel subLevel) {
        var bounds = subLevel.getPlot().getBoundingBox();
        List<LevelChunk> chunks = new ArrayList<>();
        for (var holder : subLevel.getPlot().getLoadedChunks()) chunks.add(holder.getChunk());
        chunks.sort(Comparator.comparingLong(chunk -> chunk.getPos().toLong()));

        int blocks = 0;
        int blockEntities = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        long hash = STRUCTURE_HASH_OFFSET;
        hash = hashStructure(hash, bounds.maxX() - bounds.minX() + 1);
        hash = hashStructure(hash, bounds.maxY() - bounds.minY() + 1);
        hash = hashStructure(hash, bounds.maxZ() - bounds.minZ() + 1);

        for (LevelChunk chunk : chunks) {
            ChunkPos chunkPos = chunk.getPos();
            int minX = Math.max(bounds.minX(), chunkPos.getMinBlockX());
            int maxX = Math.min(bounds.maxX(), chunkPos.getMaxBlockX());
            int minZ = Math.max(bounds.minZ(), chunkPos.getMinBlockZ());
            int maxZ = Math.min(bounds.maxZ(), chunkPos.getMaxBlockZ());
            if (minX > maxX || minZ > maxZ) continue;

            LevelChunkSection[] sections = chunk.getSections();
            for (int index = 0; index < chunk.getSectionsCount(); index++) {
                LevelChunkSection section = sections[index];
                if (section.hasOnlyAir() && !section.maybeHas(BlockState::hasBlockEntity)) continue;

                int sectionMinY = chunk.getSectionYFromSectionIndex(index) << 4;
                int minY = Math.max(bounds.minY(), sectionMinY);
                int maxY = Math.min(bounds.maxY(), sectionMinY + 15);
                if (minY > maxY) continue;

                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        for (int x = minX; x <= maxX; x++) {
                            var state = section.getBlockState(x & 15, y & 15, z & 15);
                            if (state.isAir()) {
                                if (state.hasBlockEntity()
                                        && chunk.getBlockEntity(pos.set(x, y, z)) != null) blockEntities++;
                                continue;
                            }
                            blocks++;
                            if (chunk.getBlockEntity(pos.set(x, y, z)) != null) blockEntities++;
                            hash = hashStructure(hash, x - bounds.minX());
                            hash = hashStructure(hash, y - bounds.minY());
                            hash = hashStructure(hash, z - bounds.minZ());
                            hash = hashBlockState(hash, state);
                        }
                    }
                }
            }
        }
        return new PayloadStructure(blocks, blockEntities, chunks.size(), hash);
    }

    private static long hashBlockState(long hash, BlockState state) {
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        hash = hashStructure(hash, blockId == null ? "" : blockId.toString());

        List<Property<?>> properties = new ArrayList<>(state.getProperties());
        properties.sort(Comparator.comparing(Property::getName));
        hash = hashStructure(hash, properties.size());
        for (Property<?> property : properties) {
            hash = hashStructure(hash, property.getName());
            hash = hashStructure(hash, propertyValueName(state, property));
        }
        return hash;
    }

    private static <T extends Comparable<T>> String propertyValueName(
            BlockState state,
            Property<T> property
    ) {
        return property.getName(state.getValue(property));
    }

    private static long hashStructure(long hash, String value) {
        hash = hashStructure(hash, value.length());
        for (int i = 0; i < value.length(); i++) {
            hash ^= value.charAt(i);
            hash *= STRUCTURE_HASH_PRIME;
        }
        return hash;
    }

    private static long hashStructure(long hash, int value) {
        hash ^= value & 0xffffffffL;
        hash *= STRUCTURE_HASH_PRIME;
        return hash;
    }

    private static void rollbackDestination(
            ServerLevel level,
            ServerSubLevelContainer container,
            PlotTransfer transfer,
            UUID identity,
            UUID token,
            String reason,
            RuntimeException exception
    ) {
        var partial = container.getSubLevel(identity);
        boolean removalSucceeded = partial == null;
        if (partial != null) {
            try {
                container.removeSubLevel(partial, dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason.REMOVED);
                removalSucceeded = container.getSubLevel(identity) == null;
            } catch (RuntimeException cleanupFailure) {
                PocketTrace.logger().error(
                        "[PocketTransfer] rollback cleanup failed token={} uuid={}",
                        token, identity, cleanupFailure);
            }
        }

        if (removalSucceeded) {
            Pym.resize().discard(identity);
        }

        int destinationIndex = container.getIndex(
                transfer.destinationPlotX(), transfer.destinationPlotZ());
        boolean destinationFree = removalSucceeded
                && container.getSubLevel(transfer.destinationPlotX(), transfer.destinationPlotZ()) == null
                && !container.getOccupancy().get(destinationIndex);
        boolean rollbackComplete = removalSucceeded && destinationFree;
        if (exception == null) {
            PocketTrace.logger().error(
                    "[PocketTransfer] load invalid token={} uuid={} rollbackComplete={} "
                            + "destinationFree={} reason={}",
                    token, identity, rollbackComplete, destinationFree, reason);
        } else {
            PocketTrace.logger().error(
                    "[PocketTransfer] load invalid token={} uuid={} rollbackComplete={} "
                            + "destinationFree={} reason={} exception={}",
                    token, identity, rollbackComplete, destinationFree, reason,
                    exception.toString(), exception);
        }
    }

    private record PayloadBackend(
            ServerLevel sourceLevel,
            ServerSubLevelContainer sourceContainer,
            PocketedSubLevelSavedData storage,
            CompoundTag fullTag,
            int sourcePlotX,
            int sourcePlotZ,
            boolean crossDimension,
            boolean legacyReservation
    ) {}

    private record PlotTransfer(
            int destinationPlotX,
            int destinationPlotZ,
            int deltaBlocksX,
            int deltaBlocksY,
            int deltaBlocksZ
    ) {}

    private record RebaseStats(int blockEntities, int ticks, int entities) {}

    private record PayloadStructure(
            int blocks,
            int blockEntities,
            int chunks,
            long structureHash
    ) {}

    private record OrphanBlockEntityTag(
            ListTag owner,
            int index,
            String chunkKey,
            BlockPos position,
            String expectedId
    ) {}

    private record BlockEntityAudit(
            int serializedEntries,
            int validEntries,
            boolean fatal,
            List<OrphanBlockEntityTag> orphans
    ) {}

    private record PayloadIntegrity(
            int expectedChunks,
            int loadedChunks,
            int serializedBlockEntities,
            int canonicalBlockEntities,
            int validBlockEntities,
            int repairedOrphans,
            int expectedBlocks,
            int restoredBlocks,
            String proof,
            boolean valid
    ) {}

    private static boolean placementClear(ServerLevel level, AABB candidate) {
        if (level.getBlockCollisions(null, candidate).iterator().hasNext()) return false;
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return true;
        for (ServerSubLevel other : container.getAllSubLevels()) {
            if (other.isRemoved()) continue;
            var b = other.boundingBox();
            if (candidate.maxX > b.minX() && candidate.minX < b.maxX()
                    && candidate.maxY > b.minY() && candidate.minY < b.maxY()
                    && candidate.maxZ > b.minZ() && candidate.minZ < b.maxZ()) return false;
        }
        return true;
    }

    public enum PayloadState { AVAILABLE, STALE, DEPLOYED, MISSING }

    public static PayloadState payloadState(ServerLevel level, ItemStack stack) {
        UUID token = token(stack);
        if (token == null) return PayloadState.MISSING;

        ServerLevel sourceLevel = BuildSites.storedIn(level, token);
        if (sourceLevel == null) sourceLevel = PlotSources.resolve(level,
                PlotSources.dimension(storedTag(stack), DIMENSION_KEY));
        if (sourceLevel == null) return PayloadState.MISSING;

        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(sourceLevel);
        if (storage.contains(token))
            return BuildSites.current(sourceLevel, token, stack) ? PayloadState.AVAILABLE : PayloadState.STALE;
        return storage.wasDeployed(token) ? PayloadState.DEPLOYED : PayloadState.MISSING;
    }

    public static ItemStack recoveryFor(ServerLevel level, ItemStack stack) {
        return switch (payloadState(level, stack)) {
            case AVAILABLE -> stack.copy();
            case STALE, DEPLOYED, MISSING -> new ItemStack(containerItem(stack), stack.getCount());
        };
    }

    public static boolean payloadAvailable(ServerLevel level, ItemStack stack) {
        UUID token = token(stack);
        if (token == null) return false;

        ServerLevel sourceLevel = BuildSites.storedIn(level, token);
        if (sourceLevel == null) sourceLevel = PlotSources.resolve(level,
                PlotSources.dimension(storedTag(stack), DIMENSION_KEY));
        if (sourceLevel == null) return true;

        return PocketedSubLevelSavedData.getOrLoad(sourceLevel).contains(token);
    }

    public static ServerSubLevel fail(Player player, String key) {
        if (player != null) player.displayClientMessage(Component.translatable(key), true);
        return null;
    }

    private static PlacementExtents placementExtents(
            PocketRenderSnapshot snapshot,
            SubLevelData original,
            Pose3d pose,
            double scale
    ) {
        if (snapshot == null || !snapshot.hasPlacementGeometry()) {
            BoundingBox3d oldBounds = original.bounds();
            Vector3d oldPosition = new Vector3d(original.pose().position());
            return new PlacementExtents(
                    oldBounds.minX() - oldPosition.x, oldBounds.minY() - oldPosition.y, oldBounds.minZ() - oldPosition.z,
                    oldBounds.maxX() - oldPosition.x, oldBounds.maxY() - oldPosition.y, oldBounds.maxZ() - oldPosition.z
            );
        }

        int[] b = snapshot.localBounds();
        Vector3d rp = snapshot.rotationPoint();
        Quaterniond q = new Quaterniond(pose.orientation());
        double s = scale;
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        double[] xs = {b[0], b[3] + 1.0D};
        double[] ys = {b[1], b[4] + 1.0D};
        double[] zs = {b[2], b[5] + 1.0D};

        for (double x : xs) for (double y : ys) for (double z : zs) {
            Vector3d corner = new Vector3d(x, y, z).sub(rp).mul(s);
            q.transform(corner);
            minX = Math.min(minX, corner.x); minY = Math.min(minY, corner.y); minZ = Math.min(minZ, corner.z);
            maxX = Math.max(maxX, corner.x); maxY = Math.max(maxY, corner.y); maxZ = Math.max(maxZ, corner.z);
        }
        return new PlacementExtents(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static Vector3d safePosition(Vec3 click, Direction face, PlacementExtents e) {
        double x = click.x - e.centerX();
        double y = click.y - e.centerY();
        double z = click.z - e.centerZ();
        if (face.getStepX() > 0) x = click.x - e.minX() + SAFE_CLEARANCE;
        else if (face.getStepX() < 0) x = click.x - e.maxX() - SAFE_CLEARANCE;
        if (face.getStepY() > 0) y = click.y - e.minY() + SAFE_CLEARANCE;
        else if (face.getStepY() < 0) y = click.y - e.maxY() - SAFE_CLEARANCE;
        if (face.getStepZ() > 0) z = click.z - e.minZ() + SAFE_CLEARANCE;
        else if (face.getStepZ() < 0) z = click.z - e.maxZ() - SAFE_CLEARANCE;
        return new Vector3d(x, y, z);
    }

    private static double horizontalHeading(Pose3d pose) {
        Vector3d forward = new Vector3d(0.0D, 0.0D, 1.0D);
        pose.orientation().transform(forward);
        if (forward.x * forward.x + forward.z * forward.z < 1.0E-10D) return 0.0D;
        return Math.atan2(forward.x, forward.z);
    }

    private static void replaceHeldAfterDeployment(
            Player player,
            InteractionHand hand,
            ItemStack deployedStack
    ) {
        UUID deployedToken = token(deployedStack);
        ItemStack emptied = new ItemStack(containerItem(deployedStack));

        deployedStack.setCount(0);
        player.setItemInHand(hand, emptied);
        player.getInventory().setChanged();
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.inventoryMenu.broadcastChanges();
            if (serverPlayer.containerMenu != serverPlayer.inventoryMenu) serverPlayer.containerMenu.broadcastChanges();
        }
        PocketTrace.debug(
                "[PocketTransfer] carrier replaced token={} player={} hand={} "
                        + "payloadStackEmpty={} returnedContainer={} backendValid=true",
                deployedToken, player.getScoreboardName(), hand, deployedStack.isEmpty(),
                emptied.getItem().builtInRegistryHolder().key().location());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (isFilled(stack)) return;
        if (stack.has(AllDataComponents.PACKAGE_CONTENTS)) {
            super.appendHoverText(stack, context, tooltip, flag);
            return;
        }
        tooltip.add(Component.translatable("pocket.tooltip.case_hint").withStyle(ChatFormatting.GRAY));
    }

    public static @Nullable Component owner(ItemStack stack) {
        CaseSeal seal = caseSeal(stack);
        if (seal != null)
            return Component.translatable("pocket.tooltip.sealed_by", seal.ownerName()).withStyle(ChatFormatting.AQUA);
        CompoundTag tag = storedTag(stack);
        return tag != null && tag.contains(PACKED_BY_KEY)
                ? Component.translatable("pocket.tooltip.captured_by", tag.getString(PACKED_BY_KEY))
                        .withStyle(ChatFormatting.AQUA)
                : null;
    }

    public static void details(ItemStack stack, boolean advanced, List<Component> tooltip) {
        CompoundTag tag = storedTag(stack);
        if (tag == null) return;
        int[] localBounds = tag.getIntArray(PocketRenderSnapshot.LOCAL_BOUNDS_KEY);
        int[] size = tag.getIntArray(PocketRenderSnapshot.SIZE_KEY);
        String summary = null;
        if (localBounds.length == 6) {
            summary = grouped(localBounds[3] - localBounds[0] + 1) + "x"
                    + grouped(localBounds[4] - localBounds[1] + 1) + "x"
                    + grouped(localBounds[5] - localBounds[2] + 1);
        } else if (size.length == 3) {
            summary = grouped(size[0]) + "x" + grouped(size[1]) + "x" + grouped(size[2]);
        }
        String scale = com.misterblusky9.pocket.client.HudScaleText.compact(pocketedScale(stack));
        tooltip.add((summary == null ? Component.literal(scale)
                : Component.translatable("pocket.tooltip.size_at_scale", summary, scale))
                .withStyle(ChatFormatting.DARK_GRAY));

        if (!advanced || tag.getBoolean(BARE_KEY)) return;

        int entities = com.misterblusky9.pocket.pocket.PocketedEntities.count(tag);
        if (tag.contains(BLOCKS_KEY)) {
            net.minecraft.network.chat.MutableComponent contents = Component.translatable("pocket.tooltip.contents",
                    grouped(tag.getInt(BLOCKS_KEY) + tag.getInt(WELDED_BLOCKS_KEY)),
                    grouped(tag.getInt(BLOCK_ENTITIES_KEY) + tag.getInt(WELDED_BLOCK_ENTITIES_KEY)));
            tooltip.add((entities > 0
                    ? Component.translatable("pocket.tooltip.contents_entities", contents, grouped(entities))
                    : contents).withStyle(ChatFormatting.DARK_GRAY));
        } else if (entities > 0) {
            tooltip.add(Component.translatable("pocket.tooltip.entities", grouped(entities)).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (caseSeal(stack) == null) {
            tooltip.add(Component.translatable("pocket.tooltip.potato_cannon_ammo").withStyle(ChatFormatting.GOLD));
        }
    }

    private static String grouped(long value) {
        return String.format(java.util.Locale.ROOT, "%,d", value);
    }

    private record PlacementExtents(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        double centerX() { return (minX + maxX) * 0.5D; }
        double centerY() { return (minY + maxY) * 0.5D; }
        double centerZ() { return (minZ + maxZ) * 0.5D; }
    }
}
