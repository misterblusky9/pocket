package com.misterblusky9.pocket.client;

import com.misterblusky9.pocket.block.ShrinkrayControlsBlock;
import com.misterblusky9.pocket.block.ShrinkrayControlsBlockEntity;
import com.misterblusky9.pocket.network.ShrinkrayControlsScrollPayload;
import com.simibubi.create.AllSoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ShrinkrayControlsInput {
    private ShrinkrayControlsInput() {}

    public static void openScreen(BlockPos pos) {
        Minecraft.getInstance().setScreen(new ScaleSelectionScreen(pos));
    }

    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        double delta = event.getScrollDeltaY();
        if (event.isCanceled() || delta == 0.0D) return;

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null || player.isSpectator() || minecraft.screen != null
                || !(minecraft.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) return;

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof ShrinkrayControlsBlock)
                || !(level.getBlockEntity(pos) instanceof ShrinkrayControlsBlockEntity controls)
                || !controls.linked()
                || !ShrinkrayControlsBlockEntity.SLOT.testHit(level, pos, state,
                        hit.getLocation().subtract(Vec3.atLowerCornerOf(pos)))) return;

        int steps = (int) (delta > 0 ? Math.ceil(delta) : Math.floor(delta));
        event.setCanceled(true);
        if (!controls.scroll(steps)) return;

        PacketDistributor.sendToServer(new ShrinkrayControlsScrollPayload(pos, steps));
        double[] sizes = ShrinkrayControlsBlockEntity.sizes();
        float pitch = Mth.lerp(controls.selectedIndex() / (float) Math.max(1, sizes.length - 1), 1f, 1.5f);
        AllSoundEvents.SCROLL_VALUE.play(level, player, pos, 1, pitch);
    }
}
