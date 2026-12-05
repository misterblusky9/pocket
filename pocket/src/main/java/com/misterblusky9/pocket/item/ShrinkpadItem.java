package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.block.ShrinkpadBlock;
import com.simibubi.create.content.equipment.symmetryWand.SymmetryWandItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ShrinkpadItem extends BlockItem {
    public ShrinkpadItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        List<BlockPos> row = row(context);
        InteractionResult placed = super.place(context);
        if (!placed.consumesAction() || row.isEmpty()) return placed;
        Level level = context.getLevel();
        Player player = context.getPlayer();
        for (BlockPos pos : row) {
            if (ShrinkpadBlock.isPad(level.getBlockState(pos))) continue;
            player.getPersistentData().putBoolean(ShrinkpadBlock.SILENCE_SOUND, true);
            super.place(BlockPlaceContext.at(context, pos, context.getClickedFace()));
            player.getPersistentData().remove(ShrinkpadBlock.SILENCE_SOUND);
        }
        return placed;
    }

    private static List<BlockPos> row(BlockPlaceContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isShiftKeyDown() || SymmetryWandItem.presentInHotbar(player)) return List.of();
        Direction face = context.getClickedFace();
        if (!face.getAxis().isHorizontal()) return List.of();
        Level level = context.getLevel();
        Set<BlockPos> floor = ShrinkpadBlock.floor(level, context.getClickedPos().relative(face.getOpposite()));
        if (floor == null) return List.of();

        List<BlockPos> row = new ArrayList<>();
        for (BlockPos pad : floor) {
            BlockPos next = pad.relative(face);
            if (!floor.contains(next)) row.add(next);
        }
        if (row.size() < 2) return List.of();
        for (BlockPos pos : row) {
            if (!level.getBlockState(pos).canBeReplaced()) return List.of();
        }
        if (!player.isCreative() && context.getItemInHand().getCount() < row.size()) return List.of();
        return row;
    }
}
