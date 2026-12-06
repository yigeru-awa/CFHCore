package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.gui.GuiGraphics;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPCanvasScaler.Box;

/** Composites the full-screen options/load materials and the escape menu's translucent world veil. */
public final class DSPWindow {
	private DSPWindow() {
	}

	/** The options and load scene use an opaque slate base, a fading top light and separate transparent wells. */
	public static void backdrop(GuiGraphics g, int width, int height) {
		g.fill(0, 0, width, height, DSPStyle.WINDOW_BASE);
		g.fillGradient(0, 0, width, height, DSPStyle.WINDOW_LIGHT, DSPStyle.WINDOW_LIGHT & 0xFFFFFF);
	}

	public static void well(GuiGraphics g, Box box) {
		g.fill(box.x(), box.y(), box.right(), box.bottom(), DSPStyle.WELL);
	}

	public static void escape(GuiGraphics g, int width, int height) {
		// Screen.renderBlurredBackground has already processed the live world, respecting the user's blur strength.
		if (!OrbitalScene.escapeVeil(g, width, height)) {
			g.fillGradient(0, 0, width, height, 0xA2002C37, 0xB10B1921);
		}
	}
}
