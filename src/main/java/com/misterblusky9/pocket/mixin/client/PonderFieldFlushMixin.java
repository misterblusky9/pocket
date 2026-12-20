package com.misterblusky9.pocket.mixin.client;

import com.misterblusky9.pocket.client.PonderCompressionField;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PonderUI.class, remap = false)
public abstract class PonderFieldFlushMixin {
    @Inject(
            method = "renderScene(Lnet/minecraft/client/gui/GuiGraphics;IIIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/createmod/catnip/render/SuperRenderTypeBuffer;draw()V",
                    shift = At.Shift.AFTER
            )
    )
    private void pocket$drawCompressionFields(GuiGraphics graphics, int mouseX, int mouseY, int index,
                                              float partialTicks, CallbackInfo ci) {
        PonderCompressionField.flush();
    }
}
