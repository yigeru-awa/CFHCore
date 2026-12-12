package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Shared JEI and EMI surfaces. All coordinates are local to the viewer's current pose and scissor. */
public final class RecipeChrome {
	public enum Slot { INPUT, OUTPUT, CATALYST, CHANCE, CHANCE_OUTPUT }

	private RecipeChrome() {
	}

	static void window(OrbitalGeometry g, int x, int y, int w, int h) {
		g.instrument(x, y, w, h, 4, .8F, 0xD058A1C3, 0xFA142F47, 0xF606101F);
		if (w >= 48 && h >= 32) {
			g.rect(x, y + 8, 1, 12, DSPStyle.SIGNAL);
			g.rect(x + w - 1, y + h - 20, 1, 12, DSPStyle.SIGNAL);
			g.rect(x + 6, y + h - 1, 15, 1, DSPStyle.AMBER);
			g.rect(x + 23, y + h - 1, 3, 1, DSPStyle.SIGNAL_SOFT);
		}
	}

	static void tab(OrbitalGeometry g, int x, int y, int w, int h, boolean selected) {
		g.instrument(x + .6F, y, w - 1.2F, h, 3, .75F, selected ? DSPStyle.SIGNAL : DSPStyle.LINE_SOFT,
			selected ? 0xFF29617A : 0xED152C42, selected ? 0xFF112C44 : 0xF3091728);
		if (selected) {
			g.rect(x + 5, y, w - 10, 1.4F, DSPStyle.AMBER);
			g.rect(x + 4, y + h - 2, w - 8, 1, DSPStyle.SIGNAL);
		}
	}

	static void dock(OrbitalGeometry g, int x, int y, int w, int h) {
		g.instrument(x, y, w, h, 3, .75F, DSPStyle.LINE, 0xFC16344B, 0xFC0A1A2B);
		if (w >= 14 && h >= 14) {
			g.rect(x + w * .5F - 4, y, 8, 1, DSPStyle.SIGNAL);
		}
	}

	/** Confine bright marks to the outer four pixels. Bound the grid cost on large custom layouts. */
	public static void recipe(OrbitalGeometry g, int x, int y, int w, int h) {
		g.instrument(x, y, w, h, 4, .65F, 0xFF345775, 0xFF0D2035, 0xFF071222);
		if (w < 44 || h < 22) {
			return;
		}
		int spacing = Math.max(10, Math.max(w, h) / 20);
		int cols = (w - 16) / spacing;
		int rows = (h - 16) / spacing;
		float startX = x + (w - cols * spacing - 1) * .5F;
		float startY = y + (h - rows * spacing - 1) * .5F;
		for (int j = 0; j <= rows; j++) {
			for (int i = 0; i <= cols; i++) {
				g.rect(startX + i * spacing, startY + j * spacing, 1, 1, 0x235BC3E9);
			}
		}
		g.line(x + .5F, y + 4, x + 4, y + .5F, 1, DSPStyle.SIGNAL);
		g.rect(x + 4, y, 12, 1, DSPStyle.SIGNAL);
		g.rect(x + 16, y, 4, 1, DSPStyle.LINE);
		g.rect(x, y + 4, 1, 6, DSPStyle.SIGNAL_SOFT);
		g.rect(x + w - 16, y + h - 1, 12, 1, DSPStyle.SIGNAL_SOFT);
		g.line(x + w - 4, y + h - .5F, x + w - .5F, y + h - 4, 1, DSPStyle.SIGNAL_SOFT);
		for (int i = 0; i < 3; i++) {
			int tx = x + w - 6 - 3 * i;
			g.line(tx, y + 1.2F, tx - 1.2F, y + 3, 1.15F, i == 0 ? DSPStyle.AMBER : DSPStyle.LINE);
		}
	}

	/** A light floor keeps dark ores visible. Corner marks stay outside the lower-right stack count. */
	public static void slot(OrbitalGeometry g, int x, int y, int w, int h, Slot slot) {
		boolean output = slot == Slot.OUTPUT || slot == Slot.CHANCE_OUTPUT;
		boolean chance = slot == Slot.CHANCE || slot == Slot.CHANCE_OUTPUT;
		boolean catalyst = slot == Slot.CATALYST;
		int ink = chance ? DSPStyle.AMBER : catalyst ? 0xFFC6A6FF : output ? DSPStyle.SIGNAL : 0xFF70A7CA;
		g.instrument(x + .35F, y + .35F, w - .7F, h - .7F, output ? 3 : 2, .65F,
			output || chance || catalyst ? ink : 0xBF507999, output ? 0xFF215269 : 0xFF1E3852, 0xFF0A1828);
		if (w < 12 || h < 12) {
			return;
		}
		g.rect(x + 3, y + .25F, chance ? 2 : 4, 1, ink);
		g.rect(x + .25F, y + h - 5, 1, 3.5F, ink);
		if (chance) {
			g.rect(x + 6, y + .25F, 2, 1, ink);
			g.rect(x + 9, y + .25F, 2, 1, ink);
		}
		if (output) {
			g.rect(x + w * .5F - 4, y + h - 1.6F, 8, 1.3F, ink);
			g.rect(x + w - 1.4F, y + 2, 1.1F, 5, ink);
		}
	}

	static void button(OrbitalGeometry g, int x, int y, int w, int h, boolean active, boolean hover, boolean selected) {
		int edge = !active ? 0x60507191 : hover ? DSPStyle.SIGNAL : selected ? DSPStyle.AMBER : 0xBA5289A7;
		int top = !active ? 0x9B132235 : hover ? 0xFF256787 : selected ? 0xFF55382E : 0xF31D405C;
		g.instrument(x + .25F, y + .25F, w - .5F, h - .5F, Math.min(w, h) * .19F, .65F, edge,
			top, hover ? 0xFF123951 : 0xEB0A192C);
		if (selected || hover) {
			g.rect(x + 2, y + h - 1.25F, w - 5, 1, selected ? DSPStyle.AMBER : DSPStyle.SIGNAL);
		}
	}

	static void rail(OrbitalGeometry g, int x, int y, int w, int h) {
		g.instrument(x, y, w, h, 2, .5F, 0x753F7393, 0xE30A1829, 0xF00B1C30);
	}

	/** Share one segmented arrow while respecting each viewer's own time and visible progress width. */
	public static void flow(OrbitalGeometry g, int x, float cy, int width, int visible, int ink) {
		int head = width - 7;
		for (int i = 1; i < head - 1 && i < visible; i += 5) {
			g.rect(x + i, cy - .75F, Math.min(4, Math.min(head - 1, visible) - i), 1.5F, ink);
		}
		float dx = Math.min(5F, visible - head - .7F);
		if (dx > 0) {
			float tip = x + head + dx;
			g.line(x + head, cy - 3.75F, tip, cy - 3.75F + dx * .75F, 1.45F, ink);
			g.line(x + head, cy + 3.75F, tip, cy + 3.75F - dx * .75F, 1.45F, ink);
		}
	}

	/** Both viewers reserve a separate area for the title, even when the page controls are hidden. */
	public static void title(GuiGraphics graphics, int x, int y, int w, int h, int textWidth) {
		OrbitalGeometry g = new OrbitalGeometry(graphics, 0);
		g.instrument(x, y, w, h, 2, .6F, 0xB441819D, 0xFF1A415D, 0xFF112A42);
		float room = (w - textWidth) * .5F - 5;
		float cy = y + h * .5F;
		if (room >= 8) {
			g.rect(x + 4, cy - .35F, room - 4, .7F, DSPStyle.LINE);
			g.rect(x + w - room, cy - .35F, room - 4, .7F, DSPStyle.LINE);
			g.line(x + room - 1, cy + 1.8F, x + room + 1, cy - 1.8F, 1.2F, DSPStyle.SIGNAL);
			g.line(x + w - room - 1, cy + 1.8F, x + w - room + 1, cy - 1.8F, 1.2F, DSPStyle.SIGNAL);
		}
		g.finish();
	}

	/** Accents sit in the EditBox padding. The lens disappears before it can touch any input. */
	public static void search(GuiGraphics graphics, int x, int y, int w, int h, boolean focus, boolean icon) {
		OrbitalGeometry g = new OrbitalGeometry(graphics, 0);
		int ink = focus ? DSPStyle.AMBER : DSPStyle.SIGNAL;
		g.rect(x + 1, y + 3, 1.2F, h - 6, ink);
		g.rect(x + 4, y + h - 1, Math.min(22, w * .25F), 1, ink);
		if (icon) {
			RecipeGlyph.SEARCH.draw(g, x + w - 9, y + h * .5F, 4, DSPStyle.SIGNAL);
		}
		g.finish();
	}

	/** Read page arguments before translation so other languages and digit separators remain unambiguous. */
	public static boolean emiPage(GuiGraphics graphics, int cx, int y, int width, Component text, boolean sidebar) {
		if (!(text.getContents() instanceof TranslatableContents data)
				|| !(data.getKey().equals("emi.page") || data.getKey().equals("emi.page.short"))) {
			return false;
		}
		Object[] args = data.getArgs();
		if (args.length != 2 || !(args[0] instanceof Integer page) || !(args[1] instanceof Integer total)
				|| page < 1 || page > total) {
			return false;
		}
		var font = Minecraft.getInstance().font;
		Component counter = Component.translatable("cfhcore.interface.recipe.page",
			Component.literal(Integer.toString(page)).withColor(DSPStyle.AMBER & 0xFFFFFF),
			Component.literal(Integer.toString(total)).withColor(DSPStyle.TEXT & 0xFFFFFF));
		int label = font.width(counter);
		if (label + (sidebar ? 6 : 2) > width) {
			return false;
		}
		float span = width - 10;
		if (sidebar) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, 0);
			rail(g, cx - label / 2 - 3, y - 2, label + 6, 12);
			g.finish();
		} else if (total > 1 && span >= 24) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, 0);
			float left = cx - span / 2;
			float pos = (span - 4) * (page - 1) / (total - 1);
			g.rect(left, y + 9.25F, span, .65F, DSPStyle.LINE_SOFT);
			g.rect(left, y + 9.25F, pos, .65F, DSPStyle.SIGNAL_SOFT);
			g.rect(left + pos, y + 8.9F, 4, 1.1F, DSPStyle.AMBER);
			g.finish();
		}
		graphics.drawString(font, counter, cx - label / 2, y, 0xFF78ACCC, false);
		return true;
	}
}
