package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;

/** Small vector symbols keyed to actions so translations and the demo menu share the same artwork. */
final class TitleGlyph {
	private TitleGlyph() {
	}

	static void draw(OrbitalGeometry g, Component label, float x, float y, float height, int ink) {
		if (!(label.getContents() instanceof TranslatableContents text)) {
			return;
		}
		float r = height * .24F;
		float pen = Math.max(.8F, r * .15F);
		switch (text.getKey()) {
			case "cfhcore.menu.new_game", "menu.playdemo" -> {
				ring(g, x, y, r, pen, ink, 0, 24);
				g.line(x - r * .5F, y, x + r * .5F, y, pen, ink);
				g.line(x, y - r * .5F, x, y + r * .5F, pen, ink);
			}
			case "cfhcore.menu.continue" -> {
				g.line(x - r * .6F, y - r, x + r, y, pen, ink);
				g.line(x + r, y, x - r * .6F, y + r, pen, ink);
				g.line(x - r * .6F, y + r, x - r * .6F, y - r, pen, ink);
			}
			case "cfhcore.menu.load_world", "menu.resetdemo" -> {
				for (int i = -1; i <= 1; i++) {
					float top = y + (i - .5F) * .56F * r;
					g.line(x - r, top, x, top + r * .52F, pen, ink);
					g.line(x, top + r * .52F, x + r, top, pen, ink);
				}
				g.line(x - r, y - r * .84F, x, y - r * 1.3F, pen, ink);
				g.line(x, y - r * 1.3F, x + r, y - r * .84F, pen, ink);
			}
			case "menu.multiplayer" -> {
				for (int side = -1; side <= 1; side++) {
					float cx = x + side * r * .86F;
					float cy = side == 0 ? y - r * .8F : y + r * .67F;
					g.line(x, y, cx, cy, pen, ink);
					g.rect(cx - .26F * r, cy - .26F * r, .52F * r, .52F * r, ink);
				}
			}
			case "menu.online" -> {
				ring(g, x, y, r * .8F, pen, ink, 0, 24);
				g.line(x - r * 1.25F, y + r * .5F, x + r * 1.25F, y - r * .5F, pen, ink);
			}
			case "fml.menu.mods" -> {
				for (int i = 0; i < 4; i++) {
					float left = x + ((i & 1) == 0 ? -r : .15F * r);
					float top = y + (i < 2 ? -r : .15F * r);
					g.rect(left, top, .8F * r, .8F * r, ink);
				}
			}
			case "menu.options" -> {
				for (int i = -1; i <= 1; i++) {
					float cy = y + i * r * .77F;
					float cx = x + (i == 0 ? .4F : -.38F) * r;
					g.line(x - r, cy, x + r, cy, pen, ink);
					g.rect(cx - pen, cy - pen * 1.5F, 2 * pen, 3 * pen, ink);
				}
			}
			case "menu.quit" -> {
				ring(g, x, y, r, pen, ink, -4, 16);
				g.line(x, y - r * 1.14F, x, y, pen, ink);
			}
			default -> { }
		}
	}

	private static void ring(OrbitalGeometry g, float x, float y, float r, float pen, int ink, int from, int to) {
		float step = Mth.TWO_PI / 24F;
		float px = x + Mth.cos(step * from) * r;
		float py = y + Mth.sin(step * from) * r;
		for (int i = from + 1; i <= to; i++) {
			float tx = x + Mth.cos(step * i) * r;
			float ty = y + Mth.sin(step * i) * r;
			g.line(px, py, tx, ty, pen, ink);
			px = tx;
			py = ty;
		}
	}
}
