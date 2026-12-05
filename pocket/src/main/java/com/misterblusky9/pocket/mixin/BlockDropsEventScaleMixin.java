package com.misterblusky9.pocket.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.misterblusky9.pocket.scale.PlayerSpawnScale;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CommonHooks.class, remap = false)
public abstract class BlockDropsEventScaleMixin {
    @WrapOperation(
            method = "handleBlockDrops",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean pocket$dropAtPlotScale(
            ServerLevel level,
            Entity entity,
            Operation<Boolean> original,
            ServerLevel serverLevel,
            BlockPos pos
    ) {
        return PlayerSpawnScale.spawningOn(Sable.HELPER.getContaining(level, pos), () -> original.call(level, entity));
    }
}
