package com.misterblusky9.pym.internal.compat.create.mixin;

import com.misterblusky9.pym.internal.compat.create.SubLevelEmbeddingScale;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.flywheel.SubLevelEmbedding;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.flywheel.BlockEntityStorageExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.engine_room.flywheel.impl.visualization.storage.BlockEntityStorage", remap = false)
public abstract class FlywheelSubLevelEmbeddingCreateMixin {
    @Inject(method = "createRaw", at = @At("RETURN"), remap = false)
    private void pym$scaleNewSubLevelEmbedding(
            VisualizationContext context,
            BlockEntity blockEntity,
            float partialTick,
            CallbackInfoReturnable<?> cir
    ) {
        if (cir.getReturnValue() == null) return;
        if (!((Object) this instanceof BlockEntityStorageExtension storage)) return;
        if (!(Sable.HELPER.getContaining(blockEntity) instanceof ClientSubLevel subLevel) || subLevel.isRemoved()) return;

        SubLevelEmbedding info = storage.sable$getEmbeddingInfo(subLevel);
        if (info == null) return;

        SubLevelEmbeddingScale.apply(subLevel, info.embedding(), context.renderOrigin());
    }
}
