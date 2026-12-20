package com.misterblusky9.pocket.mixin.create;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.misterblusky9.pocket.compat.create.DeployerInternals;
import com.misterblusky9.pocket.pocket.DeployerBoxing;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DeployerBlockEntity.class, remap = false)
public abstract class DeployerBoxingMixin {
    @Shadow
    protected ItemStack heldItem;

    @Shadow
    protected DeployerFakePlayer player;

    @ModifyExpressionValue(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/simibubi/create/content/kinetics/deployer/DeployerHandler;shouldActivate(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"
            ),
            remap = false
    )
    private boolean pocket$extendOverBoxable(boolean original) {
        if (original || this.player == null) return original;
        DeployerBlockEntity self = (DeployerBlockEntity) (Object) this;
        return DeployerBoxing.target(self.getLevel(), self.getBlockPos(), pocket$facing(),
                this.player, this.player.getMainHandItem()) != null;
    }

    @Inject(method = "activate", at = @At("HEAD"), cancellable = true, remap = false)
    private void pocket$boxTarget(CallbackInfo ci) {
        DeployerBlockEntity self = (DeployerBlockEntity) (Object) this;
        if (this.player == null || !DeployerInternals.using(self)) return;
        if (!DeployerBoxing.box(self.getLevel(), self.getBlockPos(), pocket$facing(), this.player)) return;
        this.heldItem = this.player.getMainHandItem();
        self.setChanged();
        ci.cancel();
    }

    @Unique
    private Direction pocket$facing() {
        return ((DeployerBlockEntity) (Object) this).getBlockState().getValue(DirectionalKineticBlock.FACING);
    }

}
