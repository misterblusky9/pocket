package com.misterblusky9.pocket.mixin.client;

import com.misterblusky9.pocket.client.MagnifyingGlassGlowClip;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class MagnifyingGlassGlowClipMixin {
    @Inject(method = "doEntityOutline", at = @At("HEAD"))
    private void pocket$clipGlowToLens(CallbackInfo ci) {
        LevelRenderer renderer = (LevelRenderer) (Object) this;
        if (renderer.shouldShowEntityOutlines()) MagnifyingGlassGlowClip.clip(renderer.entityTarget());
    }
}
