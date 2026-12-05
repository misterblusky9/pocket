package com.misterblusky9.pocket.mixin.sable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.misterblusky9.pocket.block.ShrinkrayControlsNetwork;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = SubLevelAssemblyHelper.class, remap = false)
public abstract class SubLevelAssemblyControlsMoveMixin {
    @WrapMethod(method = "moveBlocks")
    private static void pocket$moveControlsLinks(
            ServerLevel level,
            SubLevelAssemblyHelper.AssemblyTransform transform,
            Iterable<BlockPos> blocks,
            Operation<Void> original
    ) {
        ShrinkrayControlsNetwork.Move move = ShrinkrayControlsNetwork.beforeMove(level, blocks);
        original.call(level, transform, blocks);
        if (move != null) move.after(level, transform);
    }
}
