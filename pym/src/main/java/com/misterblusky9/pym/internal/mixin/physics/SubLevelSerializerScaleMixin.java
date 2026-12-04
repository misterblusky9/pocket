package com.misterblusky9.pym.internal.mixin.physics;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.misterblusky9.pym.internal.scale.ScalePersistence;
import com.misterblusky9.pym.internal.physics.SubLevelLoadGuard;
import com.misterblusky9.pym.internal.scale.SubLevelParentage;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelData;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelSerializer;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SubLevelSerializer.class, remap = false)
public abstract class SubLevelSerializerScaleMixin {
    @Inject(method = "toData", at = @At("HEAD"), remap = false)
    private static void pym$persistScaleBeforeSerialize(
            ServerSubLevel subLevel,
            java.util.List<java.util.UUID> children,
            CallbackInfoReturnable<SubLevelData> cir
    ) {
        if (subLevel == null || subLevel.getUniqueId() == null) return;
        ScalePersistence.persist(subLevel);
    }

    @WrapMethod(method = "fullyLoad")
    private static ServerSubLevel pym$restoreScaleAfterLoad(
            ServerLevel level,
            SubLevelData data,
            Operation<ServerSubLevel> original
    ) {
        SubLevelLoadGuard.beginLoad();
        ServerSubLevel subLevel;
        try {
            subLevel = original.call(level, data);
        } finally {
            SubLevelLoadGuard.endLoad();
        }

        if (subLevel != null) {
            if(subLevel.getMassTracker() != null){
                MassData massTracker = subLevel.getMassTracker();
                if(massTracker.getCenterOfMass()!=null){
                    subLevel.logicalPose().rotationPoint().set(massTracker.getCenterOfMass());
                }
            }
            SubLevelParentage.restore(subLevel);
            ScalePersistence.restore(subLevel, data.bounds());
        }
        return subLevel;
    }
}
