package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.gui.GuiGraphics;

/** Procedural replacements for the verified recipe controls in EMI's 256-pixel atlases. */
final class EmiRecipeArtwork {
	private static final String WIDGETS = "textures/gui/widgets.png";
	private static final String BUTTONS = "textures/gui/buttons.png";

	private EmiRecipeArtwork() {
	}

	static boolean draw(GuiGraphics graphics, String path, int x, int y, int z, int w, int h, float u0, float v0, float u1, float v1) {
		if (!path.equals(WIDGETS) && !path.equals(BUTTONS)) {
			return false;
		}
		int u = Math.round(u0 * 256);
		int v = Math.round(v0 * 256);
		if (u0 != u / 256F || v0 != v / 256F || u1 != (u + w) / 256F || v1 != (v + h) / 256F) {
			return false;
		}
		if (path.equals(BUTTONS)) {
			return w == 12 && h == 12 && control(graphics, x, y, z, u, v);
		}
		if ((u == 0 && w == 18 && h == 18 || u == 18 && w == 26 && h == 26) && (v == 0 || v == h)) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, z);
			boolean output = u == 18;
			int edge = v != 0 ? DSPStyle.AMBER : output ? DSPStyle.SIGNAL_SOFT : DSPStyle.LINE;
			g.rect(x + .5F, y + .5F, w - 1F, h - 1F, DSPStyle.INSET);
			g.frame(x + .5F, y + .5F, w - 1F, h - 1F, edge);
			if (v != 0 || output) {
				g.rect(x + (w - 6F) / 2F, y + h - 2.4F, 6, .8F, edge);
			}
			g.finish();
			return true;
		}
		if (u == 68 && w == 14 && (v == 0 && h == 14 || v >= 14 && v + h == 28)) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, z);
			int cut = v == 0 ? 0 : v - 14;
			VanillaRecipeArtwork.flame(g, x, y - cut, cut, v != 0);
			g.finish();
			return true;
		}
		if (u == 44 && h == 17 && (v == 0 && w == 24 || v == 17 && w <= 24)) {
			flow(graphics, x, y, z, w, v == 17);
			return true;
		}
		if (v == 0 && h == 13 && (u == 82 && w == 13 || u == 95 && w == 16)) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, z);
			if (u == 82) {
				plus(g, x + 6.5F, y + 6.5F, DSPStyle.SIGNAL_SOFT);
			} else {
				g.line(x + 3, y + 3, x + 12, y + 9, 1.15F, DSPStyle.MUTED);
				g.line(x + 3, y + 9, x + 12, y + 3, 1.15F, DSPStyle.SIGNAL_SOFT);
				g.line(x + 9, y + 3, x + 12, y + 3, 1.15F, DSPStyle.SIGNAL_SOFT);
				g.line(x + 9, y + 9, x + 12, y + 9, 1.15F, DSPStyle.MUTED);
			}
			g.finish();
			return true;
		}
		return false;
	}

	private static boolean control(GuiGraphics graphics, int x, int y, int z, int u, int v) {
		if (v < 0 || v % 12 != 0 || switch (u) {
			case 0, 12, 24 -> v > 24;
			case 36 -> v != 0 && v != 12 && v != 36 && v != 48;
			case 48 -> v != 0 && v != 12 && v != 36 && v != 48 && v != 60 && v != 72;
			default -> true;
		}) {
			return false;
		}
		boolean active = v != 24;
		boolean selected = v >= 36;
		boolean hovered = v == 12 || v == 48 || v == 72;
		int accent = !active ? DSPStyle.MUTED : v >= 60 ? DSPStyle.BAR : selected || hovered ? DSPStyle.WASH : DSPStyle.TEXT;
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		g.rect(x + .3F, y + .3F, 11.4F, 11.4F, selected ? DSPStyle.CONTROL_DOWN : DSPButton.glass(active, false, hovered ? 1 : 0));
		if (selected || hovered) {
			g.rect(x + 2, y + 10.7F, 8, .75F, selected ? DSPStyle.BAR : DSPStyle.SIGNAL_SOFT);
		}
		float cx = x + 6F;
		float cy = y + 6F;
		switch (u) {
			case 0, 12 -> {
				int direction = u == 0 ? -1 : 1;
				g.line(cx - direction * 1.8F, cy - 2.6F, cx + direction * 1.6F, cy, 1.2F, accent);
				g.line(cx - direction * 1.8F, cy + 2.6F, cx + direction * 1.6F, cy, 1.2F, accent);
			}
			case 24 -> plus(g, cx, cy, accent);
			case 36 -> {
				g.rect(cx - .4F, cy - 3F, .8F, 4.8F, accent);
				g.rect(cx - 3F, cy + .3F, 6F, .8F, accent);
				g.rect(cx - 3F, cy + .3F, .9F, 2.4F, accent);
				g.rect(cx + 2.1F, cy + .3F, .9F, 2.4F, accent);
				g.rect(cx - 1.2F, cy - 3.8F, 2.4F, 1.5F, accent);
			}
			case 48 -> {
				g.line(cx, cy - 1.5F, cx - 2.5F, cy - 2.6F, 1.25F, accent);
				g.line(cx, cy - 1.5F, cx + 2.5F, cy - 2.6F, 1.25F, accent);
				g.line(cx - 2.5F, cy - 2.6F, cx - 3.1F, cy - .4F, 1.25F, accent);
				g.line(cx + 2.5F, cy - 2.6F, cx + 3.1F, cy - .4F, 1.25F, accent);
				g.line(cx - 3.1F, cy - .4F, cx, cy + 2.7F, 1.25F, accent);
				g.line(cx + 3.1F, cy - .4F, cx, cy + 2.7F, 1.25F, accent);
			}
			default -> { }
		}
		g.finish();
		return true;
	}

	private static void plus(OrbitalGeometry g, float x, float y, int color) {
		g.rect(x - 2.6F, y - .55F, 5.2F, 1.1F, color);
		g.rect(x - .55F, y - 2.6F, 1.1F, 5.2F, color);
	}

	/** EMI's animated blit supplies the already-clipped width. Apply it to the signal without changing time. */
	private static void flow(GuiGraphics graphics, int x, int y, int z, int width, boolean progress) {
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		float cy = y + 8.5F;
		if (!progress) {
			for (int i = 0; i < 3; i++) {
				g.rect(x + 1.5F + 5F * i, cy - .75F, 4F, 1.5F, DSPStyle.LINE);
			}
			g.line(x + 16F, cy - 3.9F, x + 22F, cy, 1.5F, DSPStyle.SIGNAL_SOFT);
			g.line(x + 16F, cy + 3.9F, x + 22F, cy, 1.5F, DSPStyle.SIGNAL_SOFT);
		} else {
			for (int i = 0; i < 3; i++) {
				float start = 1.5F + 5F * i;
				g.rect(x + start, cy - .75F, Math.min(4F, width - start), 1.5F, DSPStyle.SIGNAL);
			}
			float limit = Math.min(22F, width - .7F);
			if (limit > 16F) {
				float spread = (22F - limit) * .65F;
				g.line(x + 16F, cy - 3.9F, x + limit, cy - spread, 1.5F, DSPStyle.SIGNAL);
				g.line(x + 16F, cy + 3.9F, x + limit, cy + spread, 1.5F, DSPStyle.SIGNAL);
			}
		}
		g.finish();
	}
}
