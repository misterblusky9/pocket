package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.block.ShrinkrayControlsBlockEntity;
import com.misterblusky9.pocket.network.ShrinkrayControlsPlacedPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public final class ShrinkrayControlsItem extends BlockItem {
    public ShrinkrayControlsItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (ShrinkrayControlsBlockEntity.isTarget(context.getLevel().getBlockState(context.getClickedPos()))) {
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !ShrinkrayControlsBlockEntity.isTarget(state);
    }

    @Override
    protected boolean updateCustomBlockEntityTag(
            BlockPos pos, Level level, @Nullable Player player, ItemStack stack, BlockState state
    ) {
        if (!level.isClientSide() && player instanceof ServerPlayer server) {
            PacketDistributor.sendToPlayer(server, new ShrinkrayControlsPlacedPayload(pos));
        }
        return super.updateCustomBlockEntityTag(pos, level, player, stack, state);
    }
}
