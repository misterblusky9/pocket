package com.misterblusky9.pocket.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ShrinkpadBlockEntity extends BlockEntity {
    private static final int FEED_TIMEOUT_TICKS = 2;
    private static final byte UNFED = 0;
    private static final byte SHRINKING = 1;
    private static final byte GROWING = 2;

    private byte feed = UNFED;
    private long fedAt = Long.MIN_VALUE;
    private long litAt = Long.MIN_VALUE;

    public ShrinkpadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SHRINKPAD.get(), pos, state);
    }

    public void fed(boolean growing) {
        if (this.level == null) return;
        this.fedAt = this.level.getGameTime();
        setFeed(growing ? GROWING : SHRINKING);
    }

    public void lit() {
        if (this.level == null) return;
        this.litAt = this.level.getGameTime();
        setLit(true);
    }

    private void setLit(boolean lit) {
        BlockState state = getBlockState();
        if (this.level == null || !state.hasProperty(ShrinkpadBlock.LIT) || state.getValue(ShrinkpadBlock.LIT) == lit) return;
        this.level.setBlock(this.worldPosition, state.setValue(ShrinkpadBlock.LIT, lit), Block.UPDATE_CLIENTS);
    }

    private void setFeed(byte feed) {
        if (feed == this.feed || this.level == null) return;
        this.feed = feed;
        BlockState state = getBlockState();
        this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ShrinkpadBlockEntity pad) {
        if (level.isClientSide) {
            com.misterblusky9.pocket.client.ShrinkpadField.tick(pad, level,
                    pad.feed == UNFED ? null : pos, pad.feed == GROWING);
            return;
        }
        if (pad.feed != UNFED && level.getGameTime() - pad.fedAt > FEED_TIMEOUT_TICKS) pad.setFeed(UNFED);
        if (state.getValue(ShrinkpadBlock.LIT) && (pad.litAt == Long.MIN_VALUE || level.getGameTime() - pad.litAt > FEED_TIMEOUT_TICKS)) {
            pad.setLit(false);
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null && this.level.isClientSide) com.misterblusky9.pocket.client.ShrinkpadField.removed(this);
        super.setRemoved();
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putByte("Feed", this.feed);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.feed = tag.getByte("Feed");
    }
}
