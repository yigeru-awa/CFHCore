package com.onehumanawa.cfhcore.content.gui.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Shared projection surfaces. All layers stay in the caller's mesh, pose and scissor. */
public final class Projection {
	private Projection() {
	}

	public static boolean contrast() {
		return Minecraft.getInstance().options.highContrast().get();
	}

	/** One short, continuous cycle. Respect the native reduced motion and contrast settings. */
	public static float phase() {
		var options = Minecraft.getInstance().options;
		if (options.highContrast().get() || options.screenEffectScale().get() <= 0D) {
			return .3125F;
		}
		return Util.getMillis() % 12000L / 12000F;
	}

	public static void backdrop(OrbitalGeometry g, int width, int height, boolean world) {
		boolean contrast = contrast();
		boolean solid = !world || contrast;
		g.gradient(0, 0, width, height, solid ? DSPStyle.WINDOW_LIGHT : 0xBD07243C,
			solid ? DSPStyle.WINDOW_BASE : 0xD2070C22);
		if (contrast) {
			return;
		}
		float drift = Mth.sin(phase() * Mth.TWO_PI) * .04F;
		g.glow(width * (.14F + drift), 0, width * .54F, height * .72F, 0x272AE7EA);
		g.glow(width * (.88F - drift), height, width * .62F, height * .86F, 0x337F65FF);
		g.glow(width * .45F, height * 1.08F, width * .54F, height * .42F, 0x152BCAFF);
	}

	/** A wide, translucent field with a soft crest and a lower emission line. */
	public static void panel(OrbitalGeometry g, float x, float y, float w, float h) {
		boolean flat = contrast();
		float r = Math.min(9, Math.min(w, h) * .22F);
		g.rounded(x, y, w, h, r, flat ? 1 : .55F, flat ? DSPStyle.SIGNAL : 0x3775EFFF,
			flat ? 0xFF0B2035 : DSPStyle.PANEL, flat ? 0xFF060F23 : 0xD50B1230);
		if (flat || w < 28 || h < 14) {
			return;
		}
		g.beam(x + r, y + .5F, w - 2 * r, .75F, 0xA493FAFF);
		g.glow(x + w * .32F, y + h * .18F, w * .31F, h * .18F, 0x1662FFF3);
		g.glow(x + w * .72F, y + h * .76F, w * .27F, h * .23F, 0x1C8978FF);
		g.glow(x + w * .5F, y + h - 1, w * .44F, Math.min(12, h * .19F), 0x3140DEFF);
		g.beam(x + w * .12F, y + h - .6F, w * .76F, 1, DSPStyle.SIGNAL_SOFT);
	}

	/** An inset has no raised edge. Its light pools under the content instead of outlining it. */
	public static void field(OrbitalGeometry g, float x, float y, float w, float h, boolean active) {
		if (w <= 0 || h <= 0) {
			return;
		}
		float r = Math.min(5F, Math.min(w, h) * .32F);
		g.plate(x, y, w, h, r, active ? 0xCF0A2137 : 0x93061329, active ? 0xBB16455A : 0x6816324F);
		g.beam(x + 1, y + h - .65F, w - 2, active ? 1.2F : .8F, active ? DSPStyle.SIGNAL : DSPStyle.LINE);
	}

	/** Sparse, transparent wells for large storage grids. Three quads per cell, no per-cell draw calls. */
	public static void cell(OrbitalGeometry g, float x, float y, float w, float h) {
		g.gradient(x, y, w, h, 0x106EDBF4, 0x2447B9EC);
		g.beam(x + 1, y + h - .5F, w - 2, .7F, 0x526DEBFF);
	}

	public static void focus(OrbitalGeometry g, float x, float y, float w, float h, float fade) {
		g.rounded(x, y, w, h, Math.min(6, h * .32F), 1, DSPStyle.fade(DSPStyle.BAR, fade), 0, 0);
	}

	public static void selection(OrbitalGeometry g, float x, float y, float w, float h, int ink) {
		if (w <= 0 || h <= 0) {
			return;
		}
		g.plate(x, y, w, h, Math.min(5F, h * .38F), DSPStyle.fade(ink, .06F), DSPStyle.fade(ink, .23F));
		g.glow(x + w * .5F, y + h - 1, w * .49F, h * .48F, DSPStyle.fade(ink, .23F));
		g.beam(x, y + h - 1, w, 1.25F, ink);
	}

	/** A soft footprint and two narrow ellipses anchor the light column in the scene. */
	public static void emitter(OrbitalGeometry g, float cx, float base, float width, float height, float fade) {
		if (fade <= 0 || width < 20 || height < 12 || contrast()) {
			return;
		}
		float cycle = phase();
		float phase = cycle * Mth.TWO_PI;
		float radius = width * .44F;
		float depth = Math.min(7, width * .04F);
		g.glow(cx, base, radius * 1.42F, depth * 3, DSPStyle.fade(0x3A35CAFF, fade));
		g.glow(cx, base, radius, depth, DSPStyle.fade(0x5840ECFF, fade));
		float spread = radius * 1.45F;
		int previous = DSPStyle.SIGNAL & 0xFFFFFF;
		for (int i = -11; i <= 12; i++) {
			float u = i / 12F;
			float power = (.53F + .18F * Mth.cos(phase + u * 9F)) * (1 - u * u);
			int ink = OrbitalMesh.shade(0x4633E8FF, 0x568C79FF, (u + 1) * .5F);
			int next = DSPStyle.fade(ink, fade * power);
			float start = (i - 1) / 12F;
			g.shaft(cx + spread * start, cx + spread * u, base - height, cx + radius * start,
				cx + radius * u, base, previous, next);
			previous = next;
		}
		if (height > 56) {
			for (int i = 0; i < 7; i++) {
				float t = (cycle * 3 + i * .37F) % 1;
				float x = cx + (i - 3) * radius * (.29F + .08F * t);
				float y = base - height * t * .66F;
				float light = fade * Mth.sin(t * Mth.PI) * .42F;
				g.glow(x, y, 2.5F, 4, DSPStyle.fade(DSPStyle.SIGNAL, light * .32F));
				g.beam(x - 1.4F, y, 2.8F, .8F, DSPStyle.fade(DSPStyle.TEXT, light));
			}
		}
		for (int i = 0; i < 2; i++) {
			float rx = radius * (1 - i * .35F);
			float ry = depth * (1 - i * .35F);
			float px = cx + rx;
			float py = base;
			for (int j = 1; j <= 48; j++) {
				float a = j * Mth.TWO_PI / 48;
				float x = cx + rx * Mth.cos(a);
				float y = base + ry * Mth.sin(a);
				float light = .3F + .24F * Mth.sin(a) + .28F * Math.max(0, Mth.cos(2 * a - phase + i));
				g.line(px, py, x, y, .7F, DSPStyle.fade(i == 0 ? DSPStyle.SIGNAL : DSPStyle.LILAC, light * fade));
				px = x;
				py = y;
			}
		}
		g.beam(cx - radius, base, radius * 2, 1F, DSPStyle.fade(DSPStyle.SIGNAL, fade));
	}
}
