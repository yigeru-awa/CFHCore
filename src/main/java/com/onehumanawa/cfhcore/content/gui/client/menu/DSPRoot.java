package com.onehumanawa.cfhcore.content.gui.client.menu;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;

import net.neoforged.neoforge.client.gui.ModListScreen;

import com.onehumanawa.cfhcore.content.gui.client.DSPButton;

/** A menu owns its widget skins. No global widget map, synthetic hit targets or extra event bus. */
public interface DSPRoot {
	DSPButton.Skin cfhcore$skin(AbstractWidget widget);

	static DSPButton.Skin skin(Screen screen, AbstractWidget widget) {
		if (screen instanceof DSPRoot root) {
			return root.cfhcore$skin(widget);
		}
		return isDetailWindow(screen) ? DSPButton.Skin.GLASS : null;
	}

	static boolean isDetailWindow(Screen screen) {
		if (screen == null) {
			return false;
		}
		Class<?> type = screen.getClass();
		if (type == ModListScreen.class || type == ShareToLanScreen.class) {
			return true;
		}
		String pkg = type.getPackageName();
		if (pkg.equals("com.mojang.realmsclient.gui.screens")) {
			return true;
		}
		if (!pkg.startsWith("net.minecraft.client.gui.screens.")) {
			return false; // Do not take over the renderer of a third-party settings screen.
		}
		return screen instanceof OptionsSubScreen || switch (pkg) {
			case "net.minecraft.client.gui.screens.options", "net.minecraft.client.gui.screens.options.controls",
				"net.minecraft.client.gui.screens.packs", "net.minecraft.client.gui.screens.multiplayer",
				"net.minecraft.client.gui.screens.worldselection" -> true;
			default -> false;
		};
	}
}
