package com.misterblusky9.pocket.compat.vista;

import com.misterblusky9.pym.internal.compat.MixinHookCheck;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModInfo;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class VistaMixinPlugin implements IMixinConfigPlugin {
    private String version;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList mods = LoadingModList.get();
        if (mods == null || mods.getModFileById("vista") == null) return;
        version = mods.getMods().stream().filter(mod -> mod.getModId().equals("vista"))
                .map(ModInfo::getVersion).map(Object::toString).findFirst().orElse("?");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return version != null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        MixinHookCheck.warnMissing("Vista", version, targetClass, mixinInfo);
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void postApply(String targetClassName, ClassNode targetClass,
                                    String mixinClassName, IMixinInfo mixinInfo) {}
}
