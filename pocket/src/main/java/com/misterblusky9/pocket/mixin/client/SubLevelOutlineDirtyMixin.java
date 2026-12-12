package com.misterblusky9.pocket.mixin.client;

import com.misterblusky9.pocket.client.SubLevelOutlines;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class SubLevelOutlineDirtyMixin {
    @Inject(method = "sendBlockUpdated", at = @At("HEAD"))
    private void pocket$blockChanged(BlockPos pos, BlockState oldState, BlockState newState, int flags, CallbackInfo ci) {
        SubLevelOutlines.changed(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY(), pos.getZ());
    }

    @Inject(method = "setSectionDirtyWithNeighbors", at = @At("HEAD"))
    private void pocket$sectionChanged(int sectionX, int sectionY, int sectionZ, CallbackInfo ci) {
        SubLevelOutlines.changed(sectionX << 4, sectionY << 4, sectionZ << 4,
                (sectionX << 4) + 15, (sectionY << 4) + 15, (sectionZ << 4) + 15);
    }
}
