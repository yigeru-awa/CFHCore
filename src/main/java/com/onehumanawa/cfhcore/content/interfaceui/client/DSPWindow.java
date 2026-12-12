package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPCanvasScaler.Box;

/** Composites the full-screen options/load materials and the escape menu's translucent world veil. */
public final class DSPWindow {
	private DSPWindow() {
	}

	/** A low-contrast navigation grid stays behind list rows and leaves the center available to native dialogs. */
	public static void backdrop(GuiGraphics g, int width, int height) {
		OrbitalGeometry mesh = OrbitalGeometry.widget(g, 0);
		mesh.gradient(0, 0, width, height, DSPStyle.WINDOW_LIGHT, DSPStyle.WINDOW_BASE);
		int pitch = Math.max(24, height / 12);
		for (int x = width / 2 % pitch; x < width; x += pitch) {
			mesh.rect(x, 0, .6F, height, 0x0C8DEBFF);
		}
		for (int y = height / 2 % pitch; y < height; y += pitch) {
			mesh.rect(0, y, width, .6F, 0x0C8DEBFF);
			mesh.rect(0, y, pitch * .18F, 1, DSPStyle.LINE_SOFT);
			mesh.rect(width - pitch * .18F, y, pitch * .18F, 1, DSPStyle.LINE_SOFT);
		}
		mesh.finish();
	}

	public static void well(GuiGraphics g, Box box) {
		OrbitalGeometry mesh = OrbitalGeometry.widget(g, 0);
		mesh.instrument(box.x(), box.y(), box.width(), box.height(), 5F, .8F,
			DSPStyle.LINE_SOFT, DSPStyle.WELL, DSPStyle.INSET);
		mesh.rect(box.right() - 23, box.y(), 18, 1, DSPStyle.SIGNAL_SOFT);
		mesh.rect(box.x() + 5, box.bottom() - 1, 9, 1, DSPStyle.AMBER);
		mesh.finish();
	}

	/** The orbit in the unused side of the options pane turns with the tab indicator. */
	static void orbit(GuiGraphics g, Box box, int controlsRight, float page) {
		float radius = Math.min((box.right() - controlsRight) * .22F, box.height() * .30F);
		if (radius < 26) {
			return;
		}
		float cx = (controlsRight + box.right()) * .5F;
		float cy = box.y() + box.height() * .5F;
		OrbitalGeometry mesh = OrbitalGeometry.widget(g, 0);
		float stroke = Math.max(.6F, radius * .008F);
		ellipse(mesh, cx, cy, radius, radius, 0, stroke, DSPStyle.LINE);
		for (int i = 1; i <= 3; i++) {
			ellipse(mesh, cx, cy, radius * i * .27F, radius, .26F, stroke, 0x406BB6DA);
		}
		ellipse(mesh, cx, cy, radius, radius * .27F, .26F, stroke, DSPStyle.LINE_SOFT);
		float tilt = -.56F + page * .19F;
		ellipse(mesh, cx, cy, radius * 1.67F, radius * .48F, tilt, stroke, DSPStyle.SIGNAL_SOFT);
		float x = cx + radius * 1.67F * Mth.cos(tilt);
		float y = cy + radius * 1.67F * Mth.sin(tilt);
		float r = Math.max(1.3F, radius * .034F);
		mesh.rect(x - r, y - r, 2 * r, 2 * r, DSPStyle.AMBER);
		mesh.finish();
	}

	private static void ellipse(OrbitalGeometry mesh, float x, float y, float rx, float ry, float tilt,
			float stroke, int ink) {
		float c = Mth.cos(tilt);
		float s = Mth.sin(tilt);
		float px = x + c * rx;
		float py = y + s * rx;
		for (int i = 1; i <= 64; i++) {
			float dx = rx * Mth.cos(i * Mth.TWO_PI / 64F);
			float dy = ry * Mth.sin(i * Mth.TWO_PI / 64F);
			float tx = x + c * dx - s * dy;
			float ty = y + s * dx + c * dy;
			mesh.line(px, py, tx, ty, stroke, ink);
			px = tx;
			py = ty;
		}
	}

	public static void escape(GuiGraphics g, int width, int height) {
		// Screen.renderBlurredBackground has already processed the live world, respecting the user's blur strength.
		if (!OrbitalScene.escapeVeil(g, width, height)) {
			g.fillGradient(0, 0, width, height, 0xA2122D46, 0xC1050B16);
		}
	}
}
