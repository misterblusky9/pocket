package com.misterblusky9.pym.internal.compat.loconautics;

import com.misterblusky9.pym.internal.compat.MixinHookCheck;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModInfo;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class LoconauticsMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOG = LoggerFactory.getLogger("Pym");
    private static final String TRACK_CULLING = "TrackVisualSubLevelCullingMixin";
    private static final String TRACK_CULLING_VERSION = "0.1.4BETA";

    private String version;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList mods = LoadingModList.get();
        if (mods == null || mods.getModFileById("loconautics") == null) return;
        version = mods.getMods().stream().filter(mod -> mod.getModId().equals("loconautics"))
                .map(ModInfo::getVersion).map(Object::toString).findFirst().orElse("?");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (version == null) return false;
        if (mixinClassName.endsWith("." + TRACK_CULLING) && !TRACK_CULLING_VERSION.equals(version)) {
            LOG.warn("Loconautics {} is not {}, so Pym's sublevel track curve culling fix is off until it is rechecked",
                    version, TRACK_CULLING_VERSION);
            return false;
        }
        return true;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith("." + TRACK_CULLING)) return;
        MixinHookCheck.warnMissing("Loconautics", version, targetClass, mixinInfo);
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void postApply(String targetClassName, ClassNode targetClass,
                                    String mixinClassName, IMixinInfo mixinInfo) {}
}
