package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.wheels.GhostWheelBodies;
import com.misterblusky9.pym.internal.compat.loconautics.LoconauticsCompat;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = GhostWheelBodies.class, remap = false)
public abstract class GhostWheelBodiesScaleMixin {
    @WrapOperation(
            method = "attach",
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/common/SubLevelAssemblyUtil;assemble(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Ljava/lang/Iterable;Ldev/ryanhcode/sable/companion/math/BoundingBox3ic;)Ldev/ryanhcode/sable/sublevel/ServerSubLevel;"),
            remap = false)
    private static ServerSubLevel pym$inheritWheelScale(ServerLevel level, BlockPos anchor, Iterable<BlockPos> blocks,
                                                        BoundingBox3ic bounds, Operation<ServerSubLevel> original,
                                                        @Local(argsOnly = true) ServerSubLevel parent) {
        ServerSubLevel wheel = original.call(level, anchor, blocks, bounds);
        LoconauticsCompat.inheritWheel(parent, wheel);
        return wheel;
    }
}
