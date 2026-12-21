package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.ShrinkrayControlsBlockEntity;
import com.misterblusky9.pocket.item.ShrinkrayControlsItem;
import com.misterblusky9.pocket.network.ShrinkrayControlsLinkPayload;
import com.misterblusky9.pocket.network.ShrinkRayBeamColourPayload;
import com.simibubi.create.foundation.utility.CreateLang;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public final class ShrinkrayControlsLinking {
    private static final List<BlockPos> SELECTION = new ArrayList<>();
    private static ItemStack currentItem;

    private ShrinkrayControlsLinking() {}

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (currentItem == null || !event.getLevel().isClientSide() || event.getEntity().isSpectator()) return;
        BlockPos pos = event.getPos();
        BlockState state = event.getLevel().getBlockState(pos);
        if (!ShrinkrayControlsBlockEntity.isTarget(state)) return;
        if (SELECTION.contains(pos)) return;
        SELECTION.add(pos.immutable());
        Player player = event.getEntity();
        CreateLang.builder()
                .add(Component.translatable("pocket.shrinkray_controls.linked_to",
                        state.getBlock().getName().withStyle(ChatFormatting.WHITE)))
                .color(ShrinkRayBeamColourPayload.SHRINK_COLOUR)
                .sendStatus(player);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (currentItem == null || !event.getLevel().isClientSide()) return;
        if (SELECTION.remove(event.getPos())) event.setCanceled(true);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof ShrinkrayControlsItem)) {
            currentItem = null;
            return;
        }
        if (held != currentItem) {
            SELECTION.clear();
            currentItem = held;
        }
        drawOutlines(player.level());
    }

    public static void flush(BlockPos controls) {
        PacketDistributor.sendToServer(new ShrinkrayControlsLinkPayload(controls, List.copyOf(SELECTION)));
        SELECTION.clear();
        currentItem = null;
    }

    private static void drawOutlines(Level level) {
        SELECTION.removeIf(pos -> !ShrinkrayControlsBlockEntity.isTarget(level.getBlockState(pos)));
        for (BlockPos pos : SELECTION) {
            VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
            if (shape.isEmpty()) continue;
            AABB box = shape.bounds().move(pos);
            Outliner.getInstance().showAABB(pos, box)
                    .colored(ShrinkRayBeamColourPayload.SHRINK_COLOUR)
                    .lineWidth(1 / 16f);
        }
    }
}
