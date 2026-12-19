package com.onehumanawa.cfhcore.content.gui.client.artwork;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import com.onehumanawa.cfhcore.content.gui.client.CommandControls;
import com.onehumanawa.cfhcore.content.gui.client.DSPButton;
import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry;

/** Create's recipe atlas is shared with JEI layouts embedded by EMI. Leave scaled and unknown crops native. */
public final class CreateRecipeArtwork {
	private static final Component INPUT = Component.translatable("cfhcore.interface.recipe.input");
	private static final Component OUTPUT = Component.translatable("cfhcore.interface.recipe.output");

	enum Part { SLOT, CHANCE, CATALYST, ARROW, DOWN, LIGHT, SHADOW, HOT, COLD }

	private CreateRecipeArtwork() {
	}

	/** The raw ingredient count bounds the condensed grid. Omit labels when a row could occupy their space. */
	public static void mixingLabels(GuiGraphics graphics, int inputs, int outputs) {
		boolean labelInputs = inputs > 0 && inputs <= 6;
		boolean labelOutputs = outputs > 0 && outputs <= 2;
		if (!labelInputs && !labelOutputs) {
			return;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, 0);
		if (labelInputs) {
			g.rect(16, 27, 56, .7F, DSPStyle.LINE_SOFT);
			g.rect(37, 27, 14, 1, DSPStyle.SIGNAL);
			if (inputs <= 3) {
				g.rect(43.5F, 28, 1, 13, DSPStyle.LINE);
				g.line(41, 39, 44, 42, 1, DSPStyle.SIGNAL);
				g.line(47, 39, 44, 42, 1, DSPStyle.SIGNAL);
			}
		}
		if (labelOutputs) {
			g.rect(131, 27, 37, .7F, DSPStyle.LINE_SOFT);
			g.rect(143, 27, 14, 1, DSPStyle.AMBER);
			int half = outputs == 1 ? 11 : 20;
			g.rect(150 - half, 70, half * 2, .8F, DSPStyle.LINE);
			g.rect(145, 70, 10, 1, DSPStyle.AMBER);
		}
		g.finish();
		var font = Minecraft.getInstance().font;
		if (labelInputs) {
			DSPButton.label(graphics, font, INPUT, 16, 20, 56, .83F, DSPStyle.SIGNAL, true);
		}
		if (labelOutputs) {
			DSPButton.label(graphics, font, OUTPUT, 131, 20, 37, .83F, DSPStyle.AMBER, true);
		}
	}

	static Part part(int u, int v, int w, int h) {
		if (u == 19 && h == 10 && (w == 42 && v == 10 || w == 71 && v == 0)) {
			return Part.ARROW;
		}
		if (u == 20 && v == 156 && w == 18 && h == 18) {
			return Part.CHANCE;
		}
		if (u != 0) {
			return null;
		}
		return switch (v) {
			case 0 -> w == 18 && h == 18 ? Part.SLOT : null;
			case 21 -> w == 18 && h == 14 ? Part.DOWN : null;
			case 42 -> w == 52 && h == 11 ? Part.LIGHT : null;
			case 56 -> w == 52 && h == 11 ? Part.SHADOW : null;
			case 156 -> w == 18 && h == 18 ? Part.CATALYST : null;
			case 201 -> w == 169 && h == 19 ? Part.HOT : null;
			case 221 -> w == 169 && h == 19 ? Part.COLD : null;
			default -> null;
		};
	}

	static boolean draw(GuiGraphics graphics, String path, int x, int y, int z, int w, int h,
			float u0, float v0, float u1, float v1) {
		if (!path.equals("textures/gui/jei/widgets.png")) {
			return false;
		}
		int u = Math.round(u0 * 256);
		int v = Math.round(v0 * 256);
		if (u0 != u / 256F || v0 != v / 256F || u1 != (u + w) / 256F || v1 != (v + h) / 256F) {
			return false;
		}
		Part part = part(u, v, w, h);
		if (part == null) {
			return false;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		switch (part) {
			case SLOT -> RecipeChrome.slot(g, x, y, w, h, RecipeChrome.Slot.INPUT);
			case CATALYST -> RecipeChrome.slot(g, x, y, w, h, RecipeChrome.Slot.CATALYST);
			case CHANCE -> RecipeChrome.slot(g, x, y, w, h, RecipeChrome.Slot.CHANCE);
			case ARROW -> {
				g.rect(x + 1, y + 4.5F, w - 15, 1, DSPStyle.LINE);
				g.rect(x + 1, y + 3.5F, 3, 3, DSPStyle.SIGNAL);
				CommandControls.chevron(g, x + w - 10, y + 5, 4, 7, true, DSPStyle.LINE);
				CommandControls.chevron(g, x + w - 5, y + 5, 4, 7, true, DSPStyle.SIGNAL);
			}
			case DOWN -> {
				g.rect(x + 1, y + 2, 9, 1.2F, DSPStyle.LINE);
				g.line(x + 10, y + 2.5F, x + 14, y + 6.5F, 1.3F, DSPStyle.SIGNAL);
				g.rect(x + 13.35F, y + 6, 1.3F, 6, DSPStyle.SIGNAL);
				g.line(x + 10.7F, y + 9, x + 14, y + 12.5F, 1.3F, DSPStyle.SIGNAL);
				g.line(x + 17.3F, y + 9, x + 14, y + 12.5F, 1.3F, DSPStyle.SIGNAL);
			}
			case LIGHT, SHADOW -> platform(g, x + 26, y + 5, part == Part.LIGHT);
			case HOT, COLD -> {
				boolean heated = part == Part.HOT;
				int edge = heated ? DSPStyle.AMBER : DSPStyle.LINE;
				g.plate(x, y, w, h, 5, 0x95163249, 0xAC0C182B);
				g.beam(x, y + h - 1, w, 1, edge);
				if (heated) {
					g.rect(x + 126, y + 3, .8F, 13, DSPStyle.LINE_SOFT);
				}
			}
		}
		g.finish();
		return true;
	}

	private static void platform(OrbitalGeometry g, float x, float y, boolean heated) {
		int ink = heated ? DSPStyle.AMBER : DSPStyle.SIGNAL;
		g.glow(x, y, 25, 5, DSPStyle.fade(ink, .38F));
		int light = DSPStyle.fade(ink, .16F);
		g.shaft(x - 19, x, y - 14, x - 13, x, y, ink & 0xFFFFFF, light);
		g.shaft(x, x + 19, y - 14, x, x + 13, y, light, ink & 0xFFFFFF);
		arc(g, x, y, 23, 3.7F, 0, Mth.TWO_PI, 40, .65F, DSPStyle.fade(ink, .48F));
		arc(g, x, y, 16, 2.1F, .25F, Mth.PI - .25F, 18, 1, ink);
		g.beam(x - 10, y, 20, 1F, ink);
	}

	private static void arc(OrbitalGeometry g, float x, float y, float rx, float ry, float start, float end,
			int segments, float weight, int ink) {
		float ax = x + Mth.cos(start) * rx;
		float ay = y + Mth.sin(start) * ry;
		for (int i = 1; i <= segments; i++) {
			float a = start + (end - start) * i / segments;
			float bx = x + Mth.cos(a) * rx;
			float by = y + Mth.sin(a) * ry;
			g.line(ax, ay, bx, by, weight, ink);
			ax = bx;
			ay = by;
		}
	}
}
