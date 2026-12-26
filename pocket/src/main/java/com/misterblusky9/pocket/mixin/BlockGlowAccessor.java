package com.misterblusky9.pocket.mixin;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.function.ToIntFunction;

@Mixin(BlockBehaviour.Properties.class)
public interface BlockGlowAccessor {
    @Accessor("lightEmission")
    ToIntFunction<BlockState> pocket$lightEmission();

    @Accessor("emissiveRendering")
    BlockBehaviour.StatePredicate pocket$emissiveRendering();
}
