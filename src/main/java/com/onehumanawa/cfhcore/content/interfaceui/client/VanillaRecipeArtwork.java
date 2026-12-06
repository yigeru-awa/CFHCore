package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.gui.GuiGraphics;

/** Recipe-viewer artwork only; native viewers still own the stacks, hitboxes, progress masks and captions. */
final class VanillaRecipeArtwork {
	private static final String GRINDSTONE = "textures/gui/container/grindstone.png";
	private static final String BREWING = "textures/gui/container/brewing_stand.png";

	private VanillaRecipeArtwork() {
	}

	static boolean vanillaCrop(GuiGraphics graphics, String path, int x, int y, int z, int w, int h,
			float u0, float v0, float u1, float v1) {
		if (!path.equals(GRINDSTONE) && !path.equals(BREWING)) {
			return false;
		}
		int u = Math.round(u0 * 256);
		int v = Math.round(v0 * 256);
		int part = vanillaPart(path, w, h, u, v, u0, v0, u1, v1);
		if (part == 0) {
			return false;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		switch (part) {
			case 1 -> {
				panel(g, x, y, w, h);
				well(g, x + 18, y + 3, false);
				well(g, x + 18, y + 24, false);
				well(g, x + 98, y + 18, true);
				g.line(x + 37, y + 13, x + 52, y + 26, .8F, DSPStyle.LINE);
				g.line(x + 37, y + 33, x + 52, y + 26, .8F, DSPStyle.LINE);
				flow(g, x + 53, y + 18, 41, 16, 41, DSPStyle.SIGNAL);
			}
			case 2 -> {
				panel(g, x, y, w, h);
				well(g, x, y + 2, false);
				well(g, x + 39, y + 36, false);
				well(g, x + 62, y + 2, false);
				well(g, x + 85, y + 36, true);
				g.rect(x + 22, y + 10, 19, 1, DSPStyle.LINE);
				g.rect(x + 39, y + 25, 40, 1, DSPStyle.LINE);
				down(g, x + 81, y + 2, 9, 28, 28, DSPStyle.LINE);
			}
			case 3 -> down(g, x, y, w, 28, h, DSPStyle.SIGNAL);
			case 4 -> bubbles(g, x, y - v, w, 29, v);
			case 5 -> heat(g, x, y, w);
			default -> throw new IllegalStateException("Unknown vanilla recipe artwork part");
		}
		g.finish();
		return true;
	}

	static int vanillaPart(String path, int w, int h, int u, int v, float u0, float v0, float u1, float v1) {
		if (w <= 0 || h <= 0 || u0 != u / 256F || v0 != v / 256F || u1 != (u + w) / 256F || v1 != (v + h) / 256F) {
			return 0;
		}
		if (path.equals(GRINDSTONE)) {
			return u == 30 && v == 15 && w == 116 && h == 56 ? 1 : 0;
		}
		if (!path.equals(BREWING)) {
			return 0;
		}
		if (u == 16 && v == 14 && w == 103 && h == 61) {
			return 2;
		}
		if (u == 176 && v == 0 && w == 9 && h <= 28) {
			return 3;
		}
		if (u == 185 && v >= 0 && w == 12 && v + h == 29) {
			return 4;
		}
		return u == 176 && v == 29 && w == 18 && h == 4 ? 5 : 0;
	}

	/** Whole JEI sprites use their resolved logical size; animation calls also supply crop coordinates. */
	static boolean jeiSprite(GuiGraphics graphics, String sprite, int x, int y, int z, int w, int h,
			int sourceW, int sourceH, int u, int v) {
		if (w <= 0 || h <= 0 || u < 0 || v < 0 || u + w > sourceW || v + h > sourceH) {
			return false;
		}
		int part = switch (sprite) {
			case "brewing_stand_background_v2" -> w == 64 && h == 60 && u == 0 && v == 0 ? 1 : 0;
			case "brewing_stand_arrow" -> w == 7 && sourceH == 27 && u == 0 && v == 0 ? 2 : 0;
			case "brewing_stand_bubbles" -> w == 11 && sourceH == 28 && u == 0 && v + h == 28 ? 3 : 0;
			case "brewing_stand_blaze_heat" -> w == 18 && h == 4 && u == 0 && v == 0 ? 4 : 0;
			case "icons/flame_empty" -> w == 14 && h == 14 && u == 0 && v == 0 ? 5 : 0;
			case "icons/flame" -> w == 14 && sourceH == 14 && u == 0 && v + h == 14 ? 6 : 0;
			case "recipe_arrow" -> w == 22 && h == 16 && u == 0 && v == 0 ? 7 : 0;
			case "recipe_arrow_filled" -> sourceW == 22 && h == 16 && u == 0 && v == 0 ? 8 : 0;
			default -> 0;
		};
		if (part == 0) {
			return false;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		switch (part) {
			case 1 -> {
				panel(g, x, y, w, h);
				well(g, x, y + 35, false);
				well(g, x + 23, y + 42, false);
				well(g, x + 46, y + 35, false);
				well(g, x + 23, y + 1, false);
				g.rect(x + 9, y + 32, 46, .8F, DSPStyle.LINE);
				down(g, x + 43, y + 2, 7, 27, 27, DSPStyle.LINE);
			}
			case 2 -> down(g, x, y, w, 27, h, DSPStyle.SIGNAL);
			case 3 -> bubbles(g, x, y - v, w, 28, v);
			case 4 -> heat(g, x, y, w);
			case 5, 6 -> flame(g, x, y - v, v, part == 6);
			case 7, 8 -> flow(g, x, y, 22, 16, w, part == 8 ? DSPStyle.SIGNAL : DSPStyle.LINE);
			default -> throw new IllegalStateException("Unknown JEI recipe artwork part");
		}
		g.finish();
		return true;
	}

	static void flame(OrbitalGeometry g, int x, int y, int cut, boolean active) {
		if (!active) {
			g.rect(x, y, 14, 14, DSPStyle.WELL);
			g.frame(x, y, 14, 14, DSPStyle.LINE_SOFT);
		}
		int ink = active ? DSPStyle.BAR : DSPStyle.LINE;
		for (int i = 0; i < 3; i++) {
			int top = Math.max(cut, i == 1 ? 2 : 5);
			g.rect(x + 3 + 3 * i, y + top, 1.8F, 11 - top, ink);
		}
		if (cut <= 11) {
			g.rect(x + 2, y + 11, 10, 1.2F, ink);
		}
	}

	private static void panel(OrbitalGeometry g, int x, int y, int w, int h) {
		g.gradient(x, y, w, h, 0x9F35535F, 0xB0192934);
		g.frame(x, y, w, h, DSPStyle.LINE_SOFT);
	}

	private static void well(OrbitalGeometry g, int x, int y, boolean output) {
		g.rect(x + .45F, y + .45F, 17.1F, 17.1F, DSPStyle.INSET);
		g.frame(x + .45F, y + .45F, 17.1F, 17.1F, output ? DSPStyle.SIGNAL_SOFT : DSPStyle.LINE);
	}

	private static void flow(OrbitalGeometry g, int x, int y, int width, int h, int visible, int ink) {
		float cy = y + h * .5F;
		g.rect(x + 1, cy - .55F, visible - 2, 1.1F, ink);
		if (visible > width - 5) {
			float dx = Math.min(width - 1F, visible - .65F) - (width - 5F);
			g.line(x + width - 5, cy - 3.2F, x + width - 5 + dx, cy - 3.2F + dx * .8F, 1F, ink);
			g.line(x + width - 5, cy + 3.2F, x + width - 5 + dx, cy + 3.2F - dx * .8F, 1F, ink);
		}
	}

	private static void down(OrbitalGeometry g, int x, int y, int w, int full, int height, int ink) {
		float cx = x + w * .5F;
		g.rect(cx - .7F, y + 1, 1.4F, Math.min(height - 1, full - 2), ink);
		if (height > full - 5) {
			float step = Math.min(4F, height - (full - 5) - .6F);
			g.line(cx - 3.1F, y + full - 5, cx - 3.1F + step * .775F, y + full - 5 + step, 1F, ink);
			g.line(cx + 3.1F, y + full - 5, cx + 3.1F - step * .775F, y + full - 5 + step, 1F, ink);
		}
	}

	private static void bubbles(OrbitalGeometry g, int x, int y, int w, int h, int cut) {
		for (int i = 0; i < 5; i++) {
			int top = 2 + 5 * i;
			if (top >= cut && top + 3 <= h) {
				int sx = x + (i % 2 == 0 ? w - 4 : 1);
				g.frame(sx, y + top, 2.7F, 2.7F, DSPStyle.WASH);
			}
		}
	}

	private static void heat(OrbitalGeometry g, int x, int y, int w) {
		g.rect(x, y + .4F, w, 3.2F, DSPStyle.WELL);
		for (int i = 1; i + 2 <= w; i += 4) {
			g.rect(x + i, y + 1F, 2, 2F, DSPStyle.BAR);
		}
	}
}
