package com.misterblusky9.pocket.mixin.create;

import com.misterblusky9.pocket.compat.create.DeployerInternals;
import com.misterblusky9.pocket.item.DeployerSealing;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BeltDeployerCallbacks.class, remap = false)
public abstract class BeltDeployerSealMixin {
    @Inject(method = "onItemReceived", at = @At("HEAD"), cancellable = true, remap = false)
    private static void pocket$punchWorksCases(TransportedItemStack transported,
                                               TransportedItemStackHandlerBehaviour handler,
                                               DeployerBlockEntity deployer,
                                               CallbackInfoReturnable<ProcessingResult> cir) {
        if (!DeployerSealing.claimsWhilePunching(deployer, transported.stack)) return;
        BlockState state = deployer.getBlockState();
        if (deployer.getSpeed() == 0 || !state.hasProperty(DirectionalKineticBlock.FACING)
                || state.getValue(DirectionalKineticBlock.FACING) != Direction.DOWN) return;
        if (!DeployerInternals.waiting(deployer)) {
            cir.setReturnValue(ProcessingResult.HOLD);
            return;
        }
        DeployerBlockEntityAccessor access = (DeployerBlockEntityAccessor) deployer;
        if (access.pocket$redstoneLocked()) return;
        access.pocket$start();
        cir.setReturnValue(ProcessingResult.HOLD);
    }

    @Inject(method = "activate", at = @At("HEAD"), cancellable = true, remap = false)
    private static void pocket$sealCase(TransportedItemStack transported,
                                        TransportedItemStackHandlerBehaviour handler,
                                        DeployerBlockEntity deployer,
                                        Recipe<?> recipe,
                                        CallbackInfo ci) {
        if (!(recipe instanceof DeployerSealing.Marker)) return;
        ci.cancel();
        DeployerSealing.apply(transported, handler, deployer);
    }
}
