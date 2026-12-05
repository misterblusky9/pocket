package com.misterblusky9.pocket.compat.vista.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.misterblusky9.pocket.compat.vista.VistaViewFinderScale;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ViewFinderBlockEntity.class, remap = false)
public abstract class VistaCameraEyeMixin {
    @ModifyReturnValue(method = "getCameraEyePos", at = @At("RETURN"), remap = false)
    private Vec3 pocket$scaledEyeOffset(Vec3 eye, @Local(argsOnly = true) float partialTick) {
        return VistaViewFinderScale.eye((ViewFinderBlockEntity) (Object) this, partialTick, eye);
    }
}
