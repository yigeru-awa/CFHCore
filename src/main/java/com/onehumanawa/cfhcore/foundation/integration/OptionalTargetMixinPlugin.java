package com.onehumanawa.cfhcore.foundation.integration;

import net.neoforged.fml.loading.LoadingModList;

/**
 * Skip absent third-party targets before Mixin tries to resolve them. Vanilla targets stay mandatory.
 * FML also sees nested mods, including Sodium's renderer, that bootstrap class loaders can miss.
 */
public final class OptionalTargetMixinPlugin extends ConditionalMixinPlugin {
	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		if (targetClassName.startsWith("net.minecraft.") || targetClassName.startsWith("net.neoforged.")) {
			return true;
		}
		String resource = targetClassName.replace('.', '/') + ".class";
		var mods = LoadingModList.get();
		return hasResource(Thread.currentThread().getContextClassLoader(), resource)
			|| hasResource(OptionalTargetMixinPlugin.class.getClassLoader(), resource)
			|| hasResource(ClassLoader.getSystemClassLoader(), resource)
			|| mods != null && mods.findResource(resource) != null;
	}

	private static boolean hasResource(ClassLoader loader, String resource) {
		return loader != null && loader.getResource(resource) != null;
	}
}
