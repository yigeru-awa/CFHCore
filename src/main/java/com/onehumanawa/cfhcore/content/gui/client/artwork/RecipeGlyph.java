package com.onehumanawa.cfhcore.content.gui.client.artwork;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import com.onehumanawa.cfhcore.content.gui.client.CommandControls;
import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry;

/** Small viewer symbols, centered independently of their native buttons and tooltip bounds. */
enum RecipeGlyph {
	PREVIOUS, NEXT, ADD, TREE, HEART, CAMERA, SEARCH, GRID, STAR, SETTINGS, BOOKMARK;

	void draw(OrbitalGeometry g, float x, float y, float r, int ink) {
		switch (this) {
			case PREVIOUS, NEXT -> {
				float dir = this == NEXT ? 1 : -1;
				g.rect(x - r, y - .55F, r * 2, 1.1F, ink);
				CommandControls.chevron(g, x + dir * .5F * r, y, r, r * 1.8F, dir > 0, ink);
			}
			case ADD -> {
				g.rect(x - r, y - .6F, 2 * r, 1.2F, ink);
				g.rect(x - .6F, y - r, 1.2F, 2 * r, ink);
			}
			case TREE -> {
				g.rect(x - .5F, y - r + 1, 1, r - .5F, ink);
				g.rect(x - r, y - .5F, 2 * r, 1, ink);
				g.rect(x - 1.2F, y - r - .5F, 2.4F, 2.4F, ink);
				for (int i = -1; i <= 1; i += 2) {
					g.rect(x + i * (r - .5F) - .5F, y, 1, r - .4F, ink);
					g.rect(x + i * (r - .5F) - 1, y + r - 1.5F, 2, 2, ink);
				}
			}
			case HEART -> {
				for (int i = -1; i <= 1; i += 2) {
					float dx = r * i;
					g.line(x, y - r * .38F, x + dx * .5F, y - r * .85F, 1.15F, ink);
					g.line(x + dx * .5F, y - r * .85F, x + dx, y - r * .52F, 1.15F, ink);
					g.line(x + dx, y - r * .52F, x + dx * .93F, y + r * .06F, 1.15F, ink);
					g.line(x + dx * .93F, y, x, y + r, 1.15F, ink);
				}
			}
			case CAMERA -> {
				g.frame(x - r, y - r * .65F, 2 * r, r * 1.5F, ink);
				g.rect(x - 1.5F, y - r, 3, 1.4F, ink);
				g.frame(x - 1.2F, y - .9F, 2.4F, 2.4F, ink);
			}
			case SEARCH -> {
				for (int i = 0; i < 12; i++) {
					float a = i * Mth.TWO_PI / 12;
					float b = (i + 1) * Mth.TWO_PI / 12;
					float cx = x - r * .25F;
					float cy = y - r * .25F;
					float radius = r * .67F;
					g.line(cx + radius * Mth.cos(a), cy + radius * Mth.sin(a),
						cx + radius * Mth.cos(b), cy + radius * Mth.sin(b), 1.1F, ink);
				}
				g.line(x + r * .22F, y + r * .22F, x + r, y + r, 1.4F, ink);
			}
			case GRID -> {
				for (int i = -1; i <= 1; i++) {
					for (int j = -1; j <= 1; j++) {
						g.rect(x + i * 3 - 1, y + j * 3 - 1, 2, 2, ink);
					}
				}
			}
			case STAR -> {
				float ax = x;
				float ay = y - r;
				for (int i = 1; i <= 10; i++) {
					float a = i * Mth.TWO_PI / 10;
					float radius = i % 2 == 1 ? r * .5F : r;
					float bx = x + Mth.sin(a) * radius;
					float by = y - Mth.cos(a) * radius;
					g.line(ax, ay, bx, by, 1.05F, ink);
					ax = bx;
					ay = by;
				}
			}
			case SETTINGS -> {
				for (int i = -1; i <= 1; i++) {
					float cy = y + i * r * .75F;
					g.rect(x - r, cy - .5F, r * 2, 1, ink);
					g.rect(x + (i == 0 ? -r : r) * .4F - 1, cy - 1.35F, 2, 2.7F, ink);
				}
			}
			case BOOKMARK -> {
				g.rect(x - r * .7F, y - r, r * 1.4F, 1, ink);
				for (int i = -1; i <= 1; i += 2) {
					float sx = x + r * .7F * i;
					g.line(sx, y - r, sx, y + r, 1, ink);
					g.line(sx, y + r * .85F, x, y + r * .3F, 1, ink);
				}
			}
		}
	}

	void button(GuiGraphics graphics, int x, int y, int z, int size, boolean active, boolean hover, boolean selected) {
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		RecipeChrome.button(g, x, y, size, size, active, hover, selected);
		int ink = !active ? 0xFF708AA1 : selected ? DSPStyle.AMBER : hover ? DSPStyle.TEXT : DSPStyle.SIGNAL;
		draw(g, x + size * .5F, y + size * .5F, size * .26F, ink);
		g.finish();
	}
}
