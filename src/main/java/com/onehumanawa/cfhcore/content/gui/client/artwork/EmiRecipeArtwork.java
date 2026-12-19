package com.onehumanawa.cfhcore.content.gui.client.artwork;

import net.minecraft.client.gui.GuiGraphics;

import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry;

/** Procedural replacements for the verified recipe controls in EMI's 256-pixel atlases. */
final class EmiRecipeArtwork {
	private static final String WIDGETS = "textures/gui/widgets.png";
	private static final String BUTTONS = "textures/gui/buttons.png";

	private EmiRecipeArtwork() {
	}

	static boolean patch(GuiGraphics graphics, int x, int y, int w, int h, int u, int v, int border, int center) {
		OrbitalGeometry g;
		if (border == 4 && center == 1 && v == 0 && (u == 0 || u == 9 || u == 18 || u == 27)) {
			g = new OrbitalGeometry(graphics, 0);
			switch (u) {
				case 0 -> RecipeChrome.window(g, x, y, w, h);
				case 9, 18 -> RecipeChrome.tab(g, x, y, w, h, u == 9);
				case 27 -> RecipeChrome.recipe(g, x, y, w, h);
			}
		} else if (u == 0 && v == 16 && border == 3 && center == 6 && h == 12) {
			g = new OrbitalGeometry(graphics, 0);
			RecipeChrome.rail(g, x, y, w, h);
		} else if (border == 5 && center == 1 && v == 0 && (u == 36 || u == 47 || u == 58)) {
			g = new OrbitalGeometry(graphics, 0);
			RecipeChrome.dock(g, x, y, w, h);
		} else if (u == 0 && v == 32 && border == 8 && center == 1) {
			g = new OrbitalGeometry(graphics, 0);
			RecipeChrome.window(g, x, y, w, h);
		} else {
			return false;
		}
		g.finish();
		return true;
	}

	static boolean draw(GuiGraphics graphics, String path, int x, int y, int z, int w, int h,
			float u0, float v0, float u1, float v1) {
		if (!path.equals(WIDGETS) && !path.equals(BUTTONS)) {
			return false;
		}
		int u = Math.round(u0 * 256);
		int v = Math.round(v0 * 256);
		if (u0 != u / 256F || v0 != v / 256F || u1 != (u + w) / 256F || v1 != (v + h) / 256F) {
			return false;
		}
		if (path.equals(BUTTONS)) {
			return w == h && control(graphics, x, y, z, w, u, v);
		}
		if (w == 16 && h == 16 && (v == 146 || v == 162) && (u == 0 || u == 16 || u == 32)) {
			RecipeGlyph icon = u == 0 ? RecipeGlyph.SEARCH : u == 16 ? RecipeGlyph.GRID : RecipeGlyph.STAR;
			icon.button(graphics, x, y, z, w, true, v == 162, u == 32);
			return true;
		}
		if ((u == 0 && w == 18 && h == 18 || u == 18 && w == 26 && h == 26) && (v == 0 || v == h)) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, z);
			RecipeChrome.Slot kind = u == 18
				? (v == 0 ? RecipeChrome.Slot.OUTPUT : RecipeChrome.Slot.CHANCE_OUTPUT)
				: (v == 0 ? RecipeChrome.Slot.INPUT : RecipeChrome.Slot.CHANCE);
			RecipeChrome.slot(g, x, y, w, h, kind);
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
			OrbitalGeometry g = new OrbitalGeometry(graphics, z);
			RecipeChrome.flow(g, x, y + 8.5F, 24, w, v == 17 ? DSPStyle.SIGNAL : DSPStyle.LINE);
			g.finish();
			return true;
		}
		if (v == 0 && h == 13 && (u == 82 && w == 13 || u == 95 && w == 16)) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, z);
			if (u == 82) {
				RecipeGlyph.ADD.draw(g, x + 6.5F, y + 6.5F, 3, DSPStyle.SIGNAL_SOFT);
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

	private static boolean control(GuiGraphics graphics, int x, int y, int z, int size, int u, int v) {
		RecipeGlyph icon = buttonIcon(size, u, v);
		if (icon == null) {
			return false;
		}
		boolean active = v != size * 2;
		boolean selected = size == 12 && v >= 36;
		boolean hovered = v == size || selected && (v == 48 || v == 72);
		// A divided heart identifies recipes preferred for only some of their outputs.
		if (size == 12 && u == 48 && v >= 60) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, z);
			RecipeChrome.button(g, x, y, size, size, true, hovered, true);
			icon.draw(g, x + 6, y + 6, 3.1F, DSPStyle.AMBER);
			g.rect(x + 5.5F, y + 5.2F, 1, 3, DSPStyle.AMBER);
			g.finish();
		} else {
			icon.button(graphics, x, y, z, size, active, hovered, selected);
		}
		return true;
	}

	/** Whitelist complete crops. The same atlas holds tree controls and unrelated config icons. */
	static RecipeGlyph buttonIcon(int size, int u, int v) {
		if (v < 0 || size < 1 || v % size != 0) {
			return null;
		}
		if (size == 16 && v <= 32) {
			return u == 224 ? RecipeGlyph.PREVIOUS : u == 240 ? RecipeGlyph.NEXT : null;
		}
		if (size == 20 && v <= 20) {
			return u == 184 ? RecipeGlyph.TREE : u == 204 ? RecipeGlyph.SETTINGS : null;
		}
		if (size != 12) {
			return null;
		}
		return switch (u) {
			case 0 -> v <= 24 ? RecipeGlyph.PREVIOUS : null;
			case 12 -> v <= 24 ? RecipeGlyph.NEXT : null;
			case 24 -> v <= 24 ? RecipeGlyph.ADD : null;
			case 36 -> v <= 48 && v != 24 ? RecipeGlyph.TREE : null;
			case 48 -> v <= 72 && v != 24 ? RecipeGlyph.HEART : null;
			case 60 -> v <= 12 ? RecipeGlyph.CAMERA : null;
			default -> null;
		};
	}
}
