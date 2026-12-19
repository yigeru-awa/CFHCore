package com.onehumanawa.cfhcore.compat.iris.client;

import java.lang.reflect.Method;

import com.mojang.logging.LogUtils;

import net.minecraft.client.gui.screens.Screen;

import net.neoforged.fml.ModList;

/** Client-only shortcut. Iris owns pack selection, persistence and the entire world pipeline. */
public final class IrisShaderMenu {
	private IrisShaderMenu() {
	}

	public static boolean isAvailable() {
		return ModList.get().isLoaded("iris");
	}

	/** Resolve the optional API only when the player opens the selector. */
	public static Screen create(Screen parent) {
		if (isAvailable()) {
			try {
				Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
				Method open = api.getMethod("openMainIrisScreenObj", Object.class);
				Object iris = api.getMethod("getInstance").invoke(null);
				if (open.invoke(iris, parent) instanceof Screen screen) {
					return screen;
				}
			} catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
				LogUtils.getLogger().warn("Could not open the Iris shader pack selector", error);
			}
		}
		return null;
	}
}
