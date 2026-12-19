package com.onehumanawa.cfhcore.content.gui.client.artwork;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import com.onehumanawa.cfhcore.content.gui.client.CommandControls;
import com.onehumanawa.cfhcore.content.gui.client.DSPButton;
import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.gui.client.Projection;

/** Shared JEI and EMI surfaces. All coordinates are local to the viewer's current pose and scissor. */
public final class RecipeChrome {
	public enum Slot { INPUT, OUTPUT, CATALYST, CHANCE, CHANCE_OUTPUT }

	private RecipeChrome() {
	}

	static void window(OrbitalGeometry g, int x, int y, int w, int h) {
		Projection.panel(g, x, y, w, h);
	}

	static void tab(OrbitalGeometry g, int x, int y, int w, int h, boolean selected) {
		g.plate(x + .6F, y, w - 1.2F, h, 5, selected ? 0xE1184760 : 0xB90E273F, 0xB00C1631);
		if (selected) {
			Projection.selection(g, x + .5F, y, w - 1, h, DSPStyle.SIGNAL);
		}
	}

	static void dock(OrbitalGeometry g, int x, int y, int w, int h) {
		g.plate(x, y, w, h, 6, 0xDB102A46, 0xC3091228);
		g.beam(x, y + .5F, w, .9F, DSPStyle.LINE);
	}

	/** Keep the middle free for the real recipe and its animated machine. */
	public static void recipe(OrbitalGeometry g, int x, int y, int w, int h) {
		g.plate(x, y, w, h, 6F, 0x7208243B, 0x89061229);
		g.beam(x + 2, y + .6F, w - 4, .8F, DSPStyle.LINE);
		if (w >= 44 && h >= 22) {
			g.glow(x + w * .5F, y + h * .83F, w * .49F, h * .17F, 0x202BD3F0);
			g.beam(x + 4, y + h - .75F, w - 8, .75F, DSPStyle.LINE_SOFT);
		}
	}

	/** A short light under the subject leaves the stack count clear. Dots still identify chance slots. */
	public static void slot(OrbitalGeometry g, int x, int y, int w, int h, Slot slot) {
		boolean output = slot == Slot.OUTPUT || slot == Slot.CHANCE_OUTPUT;
		boolean chance = slot == Slot.CHANCE || slot == Slot.CHANCE_OUTPUT;
		boolean catalyst = slot == Slot.CATALYST;
		int ink = chance ? DSPStyle.AMBER : catalyst ? DSPStyle.LILAC : output ? DSPStyle.SIGNAL : 0xAF85CEDF;
		g.plate(x + .5F, y + .5F, w - 1, h - 1, 4, 0x90375171, output ? 0xB32F768A : 0x733A6A8B);
		g.beam(x + 1, y + h - 1, w - 2, output ? 1.5F : 1F, ink);
		if (w < 12 || h < 12) {
			return;
		}
		if (output || catalyst || chance) {
			g.glow(x + w * .5F, y + h - 2, w * .5F, h * .58F, DSPStyle.fade(ink, .3F));
		}
		if (chance) {
			for (int i = -1; i <= 1; i++) {
				g.rect(x + w * .5F + 3 * i - .8F, y, 1.6F, 1.25F, ink);
			}
		} else if (catalyst || output) {
			g.beam(x + 1, y + .75F, w - 2, .9F, ink);
		}
	}

	static void button(OrbitalGeometry g, int x, int y, int w, int h, boolean active, boolean hover, boolean selected) {
		CommandControls.plate(g, x, y, w, h, DSPButton.glass(active, selected, hover || selected ? 1 : 0),
			active, active && hover, 1);
		if (selected) {
			g.beam(x, y + h - 1, w, 1.4F, DSPStyle.AMBER);
		}
	}

	static void rail(OrbitalGeometry g, int x, int y, int w, int h) {
		Projection.field(g, x, y, w, h, false);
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
		g.plate(x, y, w, h, 4F, 0x6A224A66, 0x371F5163);
		float room = (w - textWidth) * .5F - 5;
		float cy = y + h * .5F;
		if (room >= 8) {
			g.beam(x + 2, cy, room - 2, .9F, DSPStyle.SIGNAL_SOFT);
			g.beam(x + w - room, cy, room - 2, .9F, DSPStyle.SIGNAL_SOFT);
		}
		g.finish();
	}

	/** Accents sit in the EditBox padding. The lens disappears before it can touch any input. */
	public static void search(GuiGraphics graphics, int x, int y, int w, int h, boolean focus, boolean icon) {
		OrbitalGeometry g = new OrbitalGeometry(graphics, 0);
		int ink = focus ? DSPStyle.AMBER : DSPStyle.SIGNAL;
		g.beam(x, y + h - 1, w, 1, ink);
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
