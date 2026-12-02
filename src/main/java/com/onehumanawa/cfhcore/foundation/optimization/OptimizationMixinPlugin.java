package com.onehumanawa.cfhcore.foundation.optimization;

import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Gate version-sensitive patches using FML's discovery list, without loading their targets. */
public final class OptimizationMixinPlugin implements IMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return switch (targetClassName) {
            case "com.simibubi.create.content.kinetics.TorquePropagator" -> hasVersion("create", "6.0.10", "6.0.10-280");
            case "vectorwing.farmersdelight.common.crafting.CookingPotRecipe" -> hasVersion("farmersdelight", "1.3.4");
            case "com.sonicether.soundphysics.SoundPhysics" -> hasVersion("sound_physics_remastered", "1.21.1-1.5.2");
            default -> false;
        };
    }

    private static boolean hasVersion(String id, String... versions) {
        LoadingModList mods = LoadingModList.get();
        if (mods == null) {
            return false;
        }
        for (var info : mods.getMods()) {
            if (id.equals(info.getModId())) {
                String actual = info.getVersion().toString();
                for (String version : versions) {
                    if (version.equals(actual)) {
                        return true;
                    }
                }
                return false;
            }
        }
        return false;
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClass, ClassNode target, String mixin, IMixinInfo info) {}
    @Override public void postApply(String targetClass, ClassNode target, String mixin, IMixinInfo info) {}
}
