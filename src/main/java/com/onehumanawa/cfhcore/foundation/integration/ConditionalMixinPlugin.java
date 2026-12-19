package com.onehumanawa.cfhcore.foundation.integration;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforgespi.language.IModInfo;

/** Mixin discovery runs before the game mod list is ready. Never load a target class to test for its presence. */
public abstract class ConditionalMixinPlugin implements IMixinConfigPlugin {
	protected static IModInfo findMod(String id) {
		var mods = LoadingModList.get();
		var file = mods == null ? null : mods.getModFileById(id);
		if (file != null) {
			for (var mod : file.getMods()) {
				if (id.equals(mod.getModId())) {
					return mod;
				}
			}
		}
		return null;
	}

	protected static boolean hasVersion(String id, String... versions) {
		var mod = findMod(id);
		if (mod == null) {
			return false;
		}
		String actual = mod.getVersion().toString();
		for (String supported : versions) {
			if (supported.equals(actual)) {
				return true;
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
