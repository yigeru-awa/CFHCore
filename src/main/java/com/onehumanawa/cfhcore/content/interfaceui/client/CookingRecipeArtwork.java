package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.gui.GuiGraphics;

/** The cooking station and the recipe viewers share the same atlas, but not the same crops or hit targets. */
public final class CookingRecipeArtwork {
	private static final String STATION = "textures/gui/cooking_pot.png";
	private static final String COOKING = "textures/gui/jei/cooking_pot.png";
	private static final String CUTTING = "textures/gui/jei/cutting_board.png";
	private static final String COMPOST = "textures/gui/jei/decomposition.png";

	enum Slice { POT, BOARD, BOARD_COMPACT, COMPOST_FULL, COMPOST_COMPACT, SLOT, CHANCE, HEAT, FLOW, TIME, XP }

	private CookingRecipeArtwork() {
	}

	/** Coordinates are texel-aligned in the installed 256-square atlases. Reject unknown or scaled draws before opening a batch. */
	static Slice slice(String path, int w, int h, float u0, float v0, float u1, float v1) {
		int u = Math.round(u0 * 256);
		int v = Math.round(v0 * 256);
		if (w < 1 || h < 1 || u0 != u / 256F || v0 != v / 256F || u1 != (u + w) / 256F || v1 != (v + h) / 256F) {
			return null;
		}
		return switch (path) {
			case COOKING -> u == 0 && v == 0 && w == 116 && h == 56 ? Slice.POT : null;
			case CUTTING -> {
				if (u == 0 && v == 0 && w == 117 && h == 57) yield Slice.BOARD;
				if (u == 4 && v == 7 && w == 107 && h == 44) yield Slice.BOARD_COMPACT;
				yield v == 58 && w == 18 && h == 18 ? (u == 0 ? Slice.SLOT : u == 18 ? Slice.CHANCE : null) : null;
			}
			case COMPOST -> {
				if (u == 0 && v == 0 && w == 118 && h == 80) yield Slice.COMPOST_FULL;
				if (u == 8 && v == 9 && w == 102 && h == 41) yield Slice.COMPOST_COMPACT;
				yield u == 119 && v == 0 && w == h && (w == 18 || w == 22) ? Slice.SLOT : null;
			}
			case STATION -> u != 176 ? null : switch (v) {
				case 0 -> w == 17 && h == 15 ? Slice.HEAT : null;
				// The block screen includes one leading texel; recipe animation ranges from zero to 24.
				case 15 -> w <= 25 && h == 17 ? Slice.FLOW : null;
				case 32 -> w == 8 && h == 11 ? Slice.TIME : null;
				case 43 -> w == 9 && h == 9 ? Slice.XP : null;
				default -> null;
			};
			default -> null;
		};
	}

	static boolean draw(GuiGraphics graphics, String path, int x, int y, int z, int w, int h,
			float u0, float v0, float u1, float v1) {
		Slice part = slice(path, w, h, u0, v0, u1, v1);
		if (part == null) {
			return false;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		switch (part) {
			case POT -> {
				card(g, x, y, w, h);
				for (int row = 0; row < 2; row++) {
					for (int col = 0; col < 3; col++) {
						slot(g, x + col * 18, y + row * 18, 18, false);
					}
				}
				slot(g, x + 94, y + 9, 18, false);
				slot(g, x + 62, y + 38, 18, false);
				slot(g, x + 94, y + 38, 18, false);
				flow(g, x + 60, y + 9, 24, DSPStyle.LINE);
				g.line(x + 103, y + 28, x + 103, y + 36, .8F, DSPStyle.LINE);
				g.line(x + 81, y + 47, x + 92, y + 47, .8F, DSPStyle.LINE);
			}
			case BOARD, BOARD_COMPACT -> {
				card(g, x, y, w, h);
				// EMI crops the JEI art at (4, 7); its live ingredient widgets move by that same amount.
				int bx = part == Slice.BOARD ? x : x - 4;
				int by = part == Slice.BOARD ? y : y - 7;
				slot(g, bx + 15, by + 7, 18, false);
				slot(g, bx + 15, by + 26, 18, false);
				g.rect(bx + 10, by + 45, 28, 1.5F, DSPStyle.CONTROL_OVER);
				g.rect(bx + 12, by + 47, 2, 1.5F, DSPStyle.LINE);
				g.rect(bx + 34, by + 47, 2, 1.5F, DSPStyle.LINE);
				flow(g, bx + 46, by + 20, 24, DSPStyle.SIGNAL);
			}
			case COMPOST_FULL, COMPOST_COMPACT -> {
				card(g, x, y, w, h);
				boolean full = part == Slice.COMPOST_FULL;
				int bx = full ? x : x - 8;
				int by = full ? y : y - 9;
				if (full) {
					slot(g, bx + 8, by + 25, 18, false);
					slot(g, bx + 92, by + 25, 18, false);
				}
				clock(g, bx + 54, by + 10);
				g.rect(bx + 28, by + 32, 40, .8F, DSPStyle.LINE);
				flow(g, bx + 66, by + 24, 24, DSPStyle.SIGNAL);
				conditions(g, bx + 40, by + (full ? 38 : 39));
			}
			case SLOT, CHANCE -> slot(g, x, y, w, part == Slice.CHANCE);
			case HEAT -> heat(g, x, y, true);
			case FLOW -> flow(g, x, y, w, DSPStyle.SIGNAL);
			case TIME -> clock(g, x, y);
			case XP -> {
				g.line(x + 4.5F, y + 1, x + 7.5F, y + 4.5F, 1.1F, DSPStyle.SIGNAL);
				g.line(x + 7.5F, y + 4.5F, x + 4.5F, y + 8, 1.1F, DSPStyle.SIGNAL);
				g.line(x + 4.5F, y + 8, x + 1.5F, y + 4.5F, 1.1F, DSPStyle.SIGNAL);
				g.line(x + 1.5F, y + 4.5F, x + 4.5F, y + 1, 1.1F, DSPStyle.SIGNAL);
			}
		}
		g.finish();
		return true;
	}

	/** Underlay only: item stacks, fill widths, heat state, labels and the recipe book remain native. */
	public static void station(OrbitalGeometry g, int x, int y, int w, int h) {
		g.gradient(x, y, w, h, 0xF33B515F, DSPStyle.WINDOW_BASE);
		g.rect(x, y, w, 1, DSPStyle.LINE);
		g.rect(x + 5, y + 4, 1.3F, 8, DSPStyle.BAR);
		g.rect(x + 5, y + 15, w - 10, 57, DSPStyle.WELL);
		g.rect(x + 5, y + 74, w - 10, .7F, DSPStyle.LINE_SOFT);
		flow(g, x + 89, y + 25, 24, DSPStyle.LINE);
		heat(g, x + 47, y + 55, false);
		g.rect(x + 131.5F, y + 43, 1, 8, DSPStyle.LINE);
		g.line(x + 129.5F, y + 49, x + 132, y + 52, .8F, DSPStyle.LINE);
		g.line(x + 134.5F, y + 49, x + 132, y + 52, .8F, DSPStyle.LINE);
		g.rect(x + 110, y + 62, 11, .8F, DSPStyle.LINE);
	}

	private static void card(OrbitalGeometry g, int x, int y, int w, int h) {
		g.gradient(x, y, w, h, 0xB3354C5A, 0xBC18232D);
	}

	public static void slot(OrbitalGeometry g, int x, int y, int size, boolean chance) {
		g.rect(x + .35F, y + .35F, size - .7F, size - .7F, DSPStyle.INSET);
		g.frame(x + .35F, y + .35F, size - .7F, size - .7F, DSPStyle.LINE_SOFT);
		if (chance) {
			// Two gold marks distinguish a possible output without covering the item count.
			g.rect(x + 1, y + 1, 3, 1, DSPStyle.BAR);
			g.rect(x + 5, y + 1, 2, 1, DSPStyle.BAR);
		}
	}

	private static void flow(OrbitalGeometry g, int x, int y, int visible, int color) {
		float cy = y + 8.5F;
		g.rect(x + 1, cy - .65F, Math.min(21, visible - 1), 1.3F, color);
		float end = Math.min(22, visible - .7F);
		if (end > 17) {
			float spread = (22 - end) * .75F;
			g.line(x + 17, cy - 3.75F, x + end, cy - spread, 1.2F, color);
			g.line(x + 17, cy + 3.75F, x + end, cy + spread, 1.2F, color);
		}
	}

	private static void heat(OrbitalGeometry g, int x, int y, boolean lit) {
		int color = lit ? DSPStyle.BAR : DSPStyle.LINE;
		g.rect(x + 2, y + 12, 13, 1.2F, color);
		for (int i = 0; i < 3; i++) {
			float sx = x + 4 + i * 4;
			float top = y + (i == 1 ? 2 : 4);
			if (lit) {
				g.line(sx, y + 10, sx + 1.3F, y + 7, 1.1F, color);
				g.line(sx + 1.3F, y + 7, sx, top, 1.1F, color);
			} else {
				g.rect(sx, y + 9, 1, 1, color);
			}
		}
	}

	private static void clock(OrbitalGeometry g, int x, int y) {
		g.frame(x + .4F, y + 2.2F, 7.2F, 7.2F, DSPStyle.LINE);
		g.rect(x + 2.5F, y + .4F, 3, 1, DSPStyle.SIGNAL);
		g.rect(x + 3.6F, y + 3.6F, .8F, 2.8F, DSPStyle.TEXT);
		g.rect(x + 4, y + 5.7F, 2, .7F, DSPStyle.TEXT);
	}

	private static void conditions(OrbitalGeometry g, int x, int y) {
		// The positions, not just the symbols, identify the native light, moisture and accelerator tooltips.
		g.plate(x + 3, y + 3, 5, 5, 2.5F, DSPStyle.BAR, DSPStyle.BAR);
		g.rect(x + 5, y + .5F, .9F, 2, DSPStyle.BAR);
		g.rect(x + 5, y + 8.5F, .9F, 2, DSPStyle.BAR);
		g.rect(x + .5F, y + 5, 2, .9F, DSPStyle.BAR);
		g.rect(x + 8.5F, y + 5, 2, .9F, DSPStyle.BAR);
		g.line(x + 15, y + 7, x + 18.5F, y + 1, 1, DSPStyle.SIGNAL);
		g.line(x + 18.5F, y + 1, x + 22, y + 7, 1, DSPStyle.SIGNAL);
		g.line(x + 15, y + 7, x + 18.5F, y + 9.5F, 1, DSPStyle.SIGNAL);
		g.line(x + 18.5F, y + 9.5F, x + 22, y + 7, 1, DSPStyle.SIGNAL);
		for (int i = 0; i < 2; i++) {
			g.line(x + 29 + i * 3, y + 3, x + 32 + i * 3, y + 5.5F, 1, DSPStyle.MUTED);
			g.line(x + 32 + i * 3, y + 5.5F, x + 29 + i * 3, y + 8, 1, DSPStyle.MUTED);
		}
	}
}
