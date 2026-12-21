package com.misterblusky9.pocket.legacy;

import com.misterblusky9.pocket.build.BuildSites;
import com.misterblusky9.pocket.build.CaseStamps;
import com.misterblusky9.pocket.item.CaseSeal;
import com.misterblusky9.pocket.item.ModDataComponents;
import com.misterblusky9.pocket.item.PocketCaseItem;
import com.misterblusky9.pocket.pocket.PocketedSubLevelSavedData;
import com.misterblusky9.pym.api.Detached;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public final class LegacyHats {
    private static final String TOKEN = "pocket_hat_token";
    private static final String EPOCH = "pocket_hat_epoch";
    private static final String CREATOR = "pocket_hat_creator";
    private static final String OFFSET = "pocket_hat_offset";
    private static final String CHILDREN = "children";
    private static final int SCAFFOLD = 8;
    private static final ResourceLocation DUMMY = ResourceLocation.fromNamespaceAndPath("pocket", "pocket_dummy");
    private static final Set<UUID> FAILED = new HashSet<>();
    public static boolean isLegacyHat(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(TOKEN);
    }

    public static @Nullable ItemStack convert(ServerLevel level, ItemStack hat, Consumer<ItemStack> give) {
        if (!isLegacyHat(hat)) return null;
        CompoundTag custom = hat.get(DataComponents.CUSTOM_DATA).copyTag();
        UUID token = custom.hasUUID(TOKEN) ? custom.getUUID(TOKEN) : null;
        if (token != null && FAILED.contains(token)) return null;
        ServerLevel from = token == null ? null : BuildSites.storedIn(level, token);
        PocketedSubLevelSavedData storage = from == null ? null : PocketedSubLevelSavedData.getOrLoad(from);
        CompoundTag saved = storage == null ? null : storage.getCopy(token);
        boolean live = legacyPayload(saved) && custom.getInt(EPOCH) == saved.getInt(EPOCH);
        if (live) {
            ItemStack filled = capture(from, storage, token, saved, offset(custom), hat.get(ModDataComponents.SEAL.get()));
            if (filled == null) {
                FAILED.add(token);
                Sable.LOGGER.error("Could not convert legacy hat {}; it stays a hat until the next try", token);
                return null;
            }
            if (!filled.isEmpty()) give.accept(filled);
        }
        return plain(hat, custom);
    }

    public static boolean legacyPayload(@Nullable CompoundTag saved) {
        return saved != null && saved.contains(CHILDREN) && !PocketCaseItem.isCasePayload(saved);
    }

    public static ItemStack recover(ServerLevel from, UUID token) {
        PocketedSubLevelSavedData storage = PocketedSubLevelSavedData.getOrLoad(from);
        CompoundTag saved = storage.getCopy(token);
        if (!legacyPayload(saved)) return ItemStack.EMPTY;
        ItemStack filled = capture(from, storage, token, saved, new int[3], null);
        return filled == null ? ItemStack.EMPTY : filled;
    }

    private static ItemStack plain(ItemStack hat, CompoundTag custom) {
        ItemStack result = hat.copy();
        custom.remove(TOKEN);
        custom.remove(EPOCH);
        custom.remove(CREATOR);
        custom.remove(OFFSET);
        if (custom.isEmpty()) result.remove(DataComponents.CUSTOM_DATA);
        else result.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        result.remove(ModDataComponents.SEAL.get());
        return result;
    }

    private static int[] offset(CompoundTag custom) {
        int[] offset = custom.getIntArray(OFFSET);
        return offset.length == 3 ? offset : new int[3];
    }

    private static @Nullable ItemStack capture(ServerLevel from, PocketedSubLevelSavedData storage, UUID token,
                                               CompoundTag saved, int[] offset, @Nullable CaseSeal seal) {
        if (!saved.hasUUID("uuid")) return null;
        ServerSubLevel root = Detached.open(from, saved.getUUID("uuid"), saved.getCompound("plot").copy(), from);
        if (root == null) return null;
        List<ServerSubLevel> riders = new ArrayList<>();
        boolean empty = false;
        try {
            for (Tag entry : saved.getList(CHILDREN, Tag.TAG_COMPOUND)) {
                CompoundTag rider = (CompoundTag) entry;
                ServerSubLevel child = Detached.open(from, rider.getUUID("uuid"), rider.getCompound("plot").copy(), from);
                if (child == null) return null;
                riders.add(child);
            }
            if (!saved.getCompound("user_data").isEmpty()) root.setUserDataTag(saved.getCompound("user_data").copy());
            PocketCaseItem.rememberHatAnchor(root, BuildSites.scaffoldOrigin(root, SCAFFOLD, offset));
            clearDummies(root);
            if (riders.isEmpty() && empty(root)) {
                empty = true;
                storage.remove(token);
                return ItemStack.EMPTY;
            }
            List<Tag> children = saved.getList(CHILDREN, Tag.TAG_COMPOUND);
            for (int i = 0; i < riders.size(); i++) {
                CompoundTag rider = (CompoundTag) children.get(i);
                riders.get(i).logicalPose().set(Detached.compose(root.logicalPose(),
                        Detached.loadPose(rider.getCompound("relative"))));
            }
            CompoundTag payload = Detached.payload(root);
            PocketCaseItem.markDetachedPayload(payload);
            if (PocketCaseItem.prepareCapturedPayload(root, payload, token, null) == null) return null;
            if (!riders.isEmpty() && PocketCaseItem.captureWelded(root, riders, payload, token, null) == null) return null;
            payload.putInt(EPOCH, saved.getInt(EPOCH));
            storage.put(token, payload);
            ItemStack filled = PocketCaseItem.rebuild(from, token, payload);
            PocketCaseItem.setPocketedScale(filled, PocketCaseItem.POCKETABLE_SCALE);
            CaseStamps.stampEpoch(filled, storage.epoch(token));
            if (seal != null) PocketCaseItem.setSeal(filled, seal);
            return filled;
        } finally {
            for (ServerSubLevel rider : riders) Detached.close(rider);
            CompoundTag held = Detached.close(root);
            if (empty && held != null) BuildSites.release(from, held);
        }
    }

    private static void clearDummies(ServerSubLevel root) {
        Block dummy = BuiltInRegistries.BLOCK.get(DUMMY);
        if (dummy == Blocks.AIR) return;
        ServerLevel level = root.getLevel();
        List<BlockPos> found = new ArrayList<>();
        for (var holder : root.getPlot().getLoadedChunks()) {
            var chunk = holder.getChunk();
            var sections = chunk.getSections();
            for (int index = 0; index < sections.length; index++) {
                if (sections[index].hasOnlyAir()) continue;
                int baseY = chunk.getSectionYFromSectionIndex(index) << 4;
                for (int y = 0; y < 16; y++)
                    for (int x = 0; x < 16; x++)
                        for (int z = 0; z < 16; z++) {
                            BlockState state = sections[index].getBlockState(x, y, z);
                            if (state.is(dummy))
                                found.add(new BlockPos(chunk.getPos().getBlockX(x), baseY + y, chunk.getPos().getBlockZ(z)));
                        }
            }
        }
        if (found.isEmpty()) return;
        for (BlockPos pos : found) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        root.getPlot().updateBoundingBox();
    }

    private static boolean empty(ServerSubLevel root) {
        for (var holder : root.getPlot().getLoadedChunks())
            for (var section : holder.getChunk().getSections())
                if (!section.hasOnlyAir()) return false;
        return true;
    }

    private LegacyHats() {}
}
