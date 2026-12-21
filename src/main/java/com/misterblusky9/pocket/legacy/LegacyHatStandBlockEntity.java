package com.misterblusky9.pocket.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public final class LegacyHatStandBlockEntity extends BlockEntity {
    private CompoundTag saved = new CompoundTag();

    public LegacyHatStandBlockEntity(BlockPos pos, BlockState state) {
        super(LegacyRegistry.standType.get(), pos, state);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        saved = tag.copy();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.merge(saved);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, LegacyHatStandBlockEntity stand) {
        if (!(level instanceof ServerLevel server)) return;
        HolderLookup.Provider registries = server.registryAccess();
        ItemStack headwear = stand.saved.contains("Headwear", Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, stand.saved.getCompound("Headwear")) : ItemStack.EMPTY;
        if (LegacyHats.isLegacyHat(headwear)) {
            ItemStack plain = LegacyHats.convert(server, headwear, filled -> drop(server, pos, filled));
            if (plain == null) return;
            headwear = plain;
        }
        drop(server, pos, headwear);
        ItemStack item = new ItemStack(state.getBlock().asItem());
        if (stand.saved.contains("SkinProfile"))
            ResolvableProfile.CODEC.parse(NbtOps.INSTANCE, stand.saved.get("SkinProfile")).result()
                    .ifPresent(profile -> item.set(DataComponents.PROFILE, profile));
        drop(server, pos, item);
        if (state.getBlock() instanceof LegacyTallHatStandBlock
                && server.getBlockState(pos.above()).is(state.getBlock())
                && server.getBlockState(pos.above()).getValue(LegacyTallHatStandBlock.HALF) == DoubleBlockHalf.UPPER)
            server.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 3);
        server.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    private static void drop(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
    }
}
