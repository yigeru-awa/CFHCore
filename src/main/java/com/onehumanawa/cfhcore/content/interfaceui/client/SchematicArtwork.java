package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Create's table and cannon console frames, keyed to their installed atlas crops. */
final class SchematicArtwork {
	private static final String TABLE = "com.simibubi.create.content.schematics.table.SchematicTableScreen";
	private static final String CANNON = "com.simibubi.create.content.schematics.cannon.SchematicannonScreen";
	private static final int ACTIVE = DSPStyle.SIGNAL;
	private static final int TRACK = 0xFF282d44;

	private SchematicArtwork() {
	}

	static boolean draw(GuiGraphics graphics, String path, int x, int y, int z, int w, int h, float u0, float v0, float u1, float v1) {
		boolean table = path.equals("textures/gui/schematics.png");
		if (!table && !path.equals("textures/gui/schematics_2.png")) {
			return false;
		}
		Screen screen = Minecraft.getInstance().screen;
		if (screen == null || !screen.getClass().getName().equals(table ? TABLE : CANNON)) {
			return false;
		}
		int u = Math.round(u0 * 256);
		int v = Math.round(v0 * 256);
		if (u0 != u / 256F || v0 != v / 256F || u1 != (u + w) / 256F || v1 != (v + h) / 256F) {
			return false;
		}
		Part part = part(table, u, v, w, h);
		if (part == null) {
			return false;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		switch (part) {
			case TABLE -> table(g, x, y);
			case CANNON_TOP -> cannonTop(g, x, y);
			case CANNON_BOTTOM -> cannonBottom(g, x, y);
			case HEADING -> {
				// Native heading uses dark ink and is rendered separately above this rail.
				g.rect(x + 1, y + 1, w - 2, h - 1, 0xFF1a1c1e);
				g.frame(x + 1, y + 1, w - 2, h - 1, DSPStyle.SIGNAL_SOFT);
			}
			case BAR -> bar(g, x, y, w, h, ACTIVE);
			case PRINTING -> bar(g, x, y + 5, w, h, ACTIVE);
			case FUEL -> bar(g, x, y, w, h, DSPStyle.AMBER);
			case HIGHLIGHT -> g.rect(x + 1.5F, y + 1.5F, 23, 23, DSPStyle.AMBER);
		}
		g.finish();
		return true;
	}

	private static Part part(boolean table, int u, int v, int w, int h) {
		if (table) {
			if (u == 10 && v == 139 && w == 214 && h == 85) {
				return Part.TABLE;
			}
			return u == 10 && v == 224 && w <= 84 && h == 16 ? Part.BAR : null;
		}
		return switch (u) {
			case 0 -> w == 213 && v == 77 && h == 42 ? Part.CANNON_TOP
				: w == 213 && v == 119 && h == 99 ? Part.CANNON_BOTTOM
				: w == 205 && v == 0 && h == 15 ? Part.HEADING : null;
			case 1 -> v == 229 && w == 26 && h == 26 ? Part.HIGHLIGHT : null;
			case 28 -> h == 16 && v == 222 && w <= 47 ? Part.FUEL
				: h == 16 && v == 239 && w == 47 ? Part.BAR : null;
			case 76 -> v == 239 && w <= 114 && h == 16 ? Part.PRINTING : null;
			case 191 -> v == 240 && w <= 16 && h == 14 ? Part.BAR : null;
			default -> null;
		};
	}

	private enum Part { TABLE, CANNON_TOP, CANNON_BOTTOM, HEADING, BAR, PRINTING, FUEL, HIGHLIGHT }

	private static void table(OrbitalGeometry g, int x, int y) {
		frame(g, x, y, 206, 85);
		g.rect(x + 2, y + 1, 202, 14, 0xFF1a1c1e);
		g.frame(x + 2, y + 1, 202, 14, DSPStyle.SIGNAL_SOFT);
		g.rect(x + 44, y + 22, 141, 20, DSPStyle.INSET);
		g.frame(x + 44, y + 22, 141, 20, DSPStyle.LINE);
		g.rect(x + 9, y + 48, 188, .65F, DSPStyle.LINE);
		well(g, x + 20, y + 58, 18, false);
		well(g, x + 165, y + 58, 18, true);
		track(g, x + 70, y + 59, 84, 16);
		arrow(g, x + 154, y + 67);
	}

	private static void cannonTop(OrbitalGeometry g, int x, int y) {
		frame(g, x, y + 4, 205, 38);
		g.rect(x + 99, y + 15, .7F, 22, DSPStyle.LINE);
		well(g, x + 14, y + 18, 18, false);
		track(g, x + 36, y + 19, 47, 16);
		well(g, x + 133, y + 18, 18, false);
		track(g, x + 154, y + 20, 16, 14);
		arrow(g, x + 168, y + 27);
		well(g, x + 173, y + 18, 18, true);
	}

	private static void cannonBottom(OrbitalGeometry g, int x, int y) {
		frame(g, x, y, 205, 99);
		g.rect(x + 12, y + 7, 4, .8F, DSPStyle.SIGNAL);
		g.rect(x + 12, y + 44, 180, .65F, DSPStyle.LINE);
		well(g, x + 14, y + 22, 18, false);
		well(g, x + 170, y + 22, 18, true);
		track(g, x + 44, y + 27, 114, 16);
		arrow(g, x + 163, y + 35);
		g.rect(x + 12, y + 70, 180, .65F, DSPStyle.LINE);
	}

	private static void frame(OrbitalGeometry g, int x, int y, int w, int h) {
		g.rect(x, y, w, h, DSPStyle.PANEL);
		g.frame(x, y, w, h, DSPStyle.LINE);
	}

	private static void well(OrbitalGeometry g, int x, int y, int size, boolean output) {
		g.rect(x, y, size, size, DSPStyle.INSET);
		g.frame(x, y, size, size, output ? DSPStyle.SIGNAL_SOFT : DSPStyle.LINE);
	}

	private static void track(OrbitalGeometry g, int x, int y, int w, int h) {
		g.rect(x, y + h / 2F - 1.5F, w, 3, TRACK);
	}

	private static void bar(OrbitalGeometry g, int x, int y, int w, int h, int color) {
		g.rect(x, y + h / 2F - 1.5F, w, 3, color);
	}

	private static void arrow(OrbitalGeometry g, int x, int y) {
		g.line(x - 3, y - 2.5F, x, y, 1.1F, DSPStyle.SIGNAL_SOFT);
		g.line(x - 3, y + 2.5F, x, y, 1.1F, DSPStyle.SIGNAL_SOFT);
	}
}
