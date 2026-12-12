package com.misterblusky9.pocket.mixin.client;

import com.misterblusky9.pocket.client.MagnifyingGlassGlowClip;
import com.misterblusky9.pocket.client.MagnifyingGlassLens;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemRenderer.class, priority = 900)
public abstract class ItemRenderLensMixin {
    @Inject(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
            at = @At("HEAD"))
    private void pocket$captureLens(ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack pose,
                                  MultiBufferSource buffers, int light, int overlay, BakedModel model,
                                  CallbackInfo ci) {
        MagnifyingGlassLens.capture(stack, context, leftHand, pose, model);
        MagnifyingGlassGlowClip.capture(stack, context, leftHand, pose, model);
    }
}
