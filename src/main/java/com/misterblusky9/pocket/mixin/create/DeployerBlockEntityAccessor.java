package com.misterblusky9.pocket.mixin.create;

import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = DeployerBlockEntity.class, remap = false)
public interface DeployerBlockEntityAccessor {
    @Accessor(value = "redstoneLocked", remap = false)
    boolean pocket$redstoneLocked();

    @Invoker(value = "start", remap = false)
    void pocket$start();
}
