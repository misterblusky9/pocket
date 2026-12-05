package com.misterblusky9.pocket.mixin.create;

import com.misterblusky9.pocket.effect.PlayerScaleTimer;
import com.simibubi.create.content.equipment.armor.RemainingAirOverlay;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = RemainingAirOverlay.class, remap = false)
public abstract class RemainingAirOverlayMixin {
    @ModifyVariable(method = "render", at = @At("STORE"), name = "isAir", require = 1)
    private boolean pocket$showWhileAirborne(boolean isAir) {
        return isAir && !PlayerScaleTimer.sizeDrowning(Minecraft.getInstance().player);
    }

    @ModifyVariable(method = "render", at = @At("STORE"), name = "canBreathe", require = 1)
    private boolean pocket$showWhileBreathing(boolean canBreathe) {
        return canBreathe && !PlayerScaleTimer.sizeDrowning(Minecraft.getInstance().player);
    }
}
