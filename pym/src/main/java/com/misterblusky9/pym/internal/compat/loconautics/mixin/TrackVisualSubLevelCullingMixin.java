package com.misterblusky9.pym.internal.compat.loconautics.mixin;

import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.simibubi.create.content.trains.track.TrackVisual;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TrackVisual.class, remap = false, priority = 1500)
public abstract class TrackVisualSubLevelCullingMixin {
    @Unique private static volatile Boolean pym$loconauticsCulls;

    @Shadow @Final protected TrackBlockEntity blockEntity;

    @Unique private Boolean pym$onSubLevel;

    @Inject(
            method = "beginFrame(Ldev/engine_room/flywheel/api/visual/DynamicVisual$Context;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0,
            remap = false)
    private void pym$keepSubLevelCurves(DynamicVisual.Context context, CallbackInfo ci) {
        if (!pym$loconauticsCulls()) return;
        if (this.pym$onSubLevel == null) {
            this.pym$onSubLevel = Sable.HELPER.getContaining(this.blockEntity) instanceof ClientSubLevel;
        }
        if (this.pym$onSubLevel) ci.cancel();
    }

    @Unique
    private static boolean pym$loconauticsCulls() {
        Boolean culls = pym$loconauticsCulls;
        if (culls == null) {
            boolean found;
            try {
                found = TrackVisual.class.getDeclaredField("loconautics$culled").getType() == boolean.class;
            } catch (NoSuchFieldException | RuntimeException e) {
                found = false;
            }
            pym$loconauticsCulls = culls = found;
        }
        return culls;
    }
}
