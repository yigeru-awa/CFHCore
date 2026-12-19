package com.onehumanawa.cfhcore.content.quest.client;

import net.minecraft.client.gui.GuiGraphics;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Frame;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;

/** Status emblems and directional links use the same coordinates as the graph's hit targets. */
final class QuestArt {
	private QuestArt() {}

	private static int tint(int ink, int alpha) {
		return alpha << 24 | ink & 0xFFFFFF;
	}

	static void compass(OrbitalGeometry g, int x, int y, int ink) {
		g.rounded(x - 10, y - 10, 20, 20, 10, 1, tint(ink, 160), FACE_DEEP, 0xFF111C28);
		for (int sign = -1; sign <= 1; sign += 2) {
			g.line(x + sign * 5, y - 5, x + sign * 7, y - 7, 1, ink);
			g.line(x + sign * 5, y + 5, x + sign * 7, y + 7, 1, ink);
		}
		g.ribbon(x - 13, x, y, y - 3, y, y + 3, ink, 0xFF2B5877);
		g.ribbon(x, x + 13, y - 3, y, y + 3, y, ink, 0xFF2B5877);
		g.ribbon(x - 3, x, y, y - 13, y, y + 13, 0xFFD9F0FF, ACCENT);
		g.ribbon(x, x + 3, y - 13, y, y + 13, y, ACCENT, 0xFF2D6691);
		g.plate(x - 1.5F, y - 1.5F, 3, 3, 1.5F, QuestPage.BASE, QuestPage.BASE);
	}

	/* State and dependency colors copied from FTB Quests' ftb_quests_theme.txt default theme. */
	static final int BORDER = 0xFF1B1D1E;
	static final int BAR = 0xFF101213;
	static final int ACCENT = 0xFF00FFFF;
	static final int CHECK = 0xFF56FF56;
	static final int WHITE = DSPStyle.TEXT;
	static final int FACE = 0xFF1E2122;
	static final int FACE_DEEP = 0xFF0E1011;
	static final int LOCKED = 0xFF999999;
	static final int NOT_STARTED = 0x96FFFFFF;
	static final int LINE_DONE = 0xFF64DC64;
	static final int LINE_OPEN = 0xB4CCA3A3;
	static final int LINE_LOCKED = 0x64CCA3A3;
	static final int LINE_FOCUS = 0xFF00C8C8;

	enum Mark {
		PIN, CLAIM, INFO, EDIT, SEARCH, FILTER, FIT, CLOSE, TEAM, LABELS, ADD, UNDO, REDO
	}

	static void panel(GuiGraphics g, int x, int y, int w, int h) {
		var mesh = OrbitalGeometry.widget(g, 0);
		mesh.rounded(x, y, w, h, 4, 1, BORDER, 0xFF222526, 0xFF151818);
		mesh.rounded(x + 1, y + 1, w - 2, h - 2, 3, 0, 0, 0xFF242728, 0xFF181A1B);
		mesh.rect(x + 3, y + 1, w - 6, 1, 0x25FFFFFF);
		mesh.finish();
	}

	static void slot(GuiGraphics graphics, int x, int y, boolean hot, boolean complete, boolean available) {
		var g = OrbitalGeometry.widget(graphics, 0);
		int rim = hot ? WHITE : complete ? CHECK : available ? QuestPage.GOLD : 0xFF555859;
		g.rect(x - 2, y - 2, 20, 20, rim);
		g.rect(x - 1, y - 1, 18, 18, hot ? 0xFF46494A : FACE_DEEP);
		g.finish();
	}

	static void rail(GuiGraphics graphics, int x, int y, int width, int height) {
		var g = OrbitalGeometry.widget(graphics, 0);
		g.rounded(x, y, width, height, 2, 1, BORDER, 0xFF1B1D1E, 0xFF101212);
		g.rect(x + width - 2, y + 2, 1, height - 4, 0x60999999);
		g.rect(x + 1, y + 2, 1, height - 4, 0x28FFFFFF);
		g.finish();
	}

	static void draftingTable(OrbitalGeometry g, int width, int height, int ox, int oy) {
		g.plate(0, 0, width, height, 0, 0xFF1B1D1E, 0xFF131516);
		for (int x = Math.floorMod(ox, 32); x < width; x += 32) {
			g.rect(x, 0, 1, height, 0x10FFFFFF);
		}
		for (int y = Math.floorMod(oy, 32); y < height; y += 32) {
			g.rect(0, y, width, 1, 0x10FFFFFF);
			for (int x = Math.floorMod(ox, 128); x < width && Math.floorMod(y - oy, 128) == 0; x += 128) {
				g.rect(x - 3, y, 7, 1, 0x28FFFFFF);
				g.rect(x, y - 3, 1, 7, 0x28FFFFFF);
			}
		}
	}

	static void arrow(OrbitalGeometry g, int x, int y, boolean left, int ink) {
		int d = left ? -2 : 2;
		g.line(x - d, y - 4, x + d, y, 1.5F, ink);
		g.line(x + d, y, x - d, y + 4, 1.5F, ink);
	}

	static void corners(OrbitalGeometry g, int x, int y, int r, int ink) {
		for (int i = -1; i <= 1; i += 2) {
			for (int j = -1; j <= 1; j += 2) {
				int a = x + i * r, b = y + j * r;
				g.rect(a - (i > 0 ? 6 : 0), b - (j > 0 ? 2 : 0), 6, 2, ink);
				g.rect(a - (i > 0 ? 2 : 0), b - (j > 0 ? 6 : 0), 2, 6, ink);
			}
		}
	}

	static void symbol(OrbitalGeometry g, Mark mark, int x, int y, int c) {
		switch (mark) {
			case PIN -> {
				g.line(x - 6, y + 6, x + 1, y - 1, 1, c);
				g.line(x - 5, y - 4, x + 4, y + 5, 2, c);
				g.line(x, y, x + 4, y - 4, 5, c);
				g.line(x + 1, y - 7, x + 7, y - 1, 2, c);
			}
			case CLAIM -> {
				g.line(x - 6, y - 6, x - 2, y, 3, c);
				g.line(x + 6, y - 6, x + 2, y, 3, c);
				g.plate(x - 4, y, 8, 8, 4, c, c);
				g.plate(x - 2, y + 2, 4, 4, 2, BAR, BAR);
			}
			case INFO -> {
				g.plate(x - 7, y - 7, 14, 14, 7, 0xFFE3E4E9, 0xFF747983);
				g.rect(x - 1, y - 4, 2, 2, BAR);
				g.rect(x - 1, y - 1, 2, 5, BAR);
				g.rect(x - 2, y + 3, 4, 1, BAR);
			}
			case EDIT -> {
				g.line(x - 4, y + 4, x + 4, y - 4, 4, c);
				g.line(x + 5, y - 5, x + 6, y - 6, 4, c);
				g.ribbon(x - 7, x - 4, y + 7, y + 4, y + 7, y + 6, c, c);
			}
			case SEARCH -> {
				g.rounded(x - 6, y - 6, 10, 10, 5, 2, c, BAR, BAR);
				g.line(x + 2, y + 2, x + 6, y + 6, 2.5F, c);
			}
			case FILTER -> {
				g.rect(x - 6, y - 4, 12, 2, c);
				g.rect(x - 4, y, 8, 2, c);
				g.rect(x - 2, y + 4, 4, 2, c);
			}
			case FIT -> {
				corners(g, x, y, 6, c);
				g.rect(x - 1, y - 1, 2, 2, c);
			}
			case CLOSE -> {
				g.line(x - 4, y - 4, x + 4, y + 4, 2, c);
				g.line(x - 4, y + 4, x + 4, y - 4, 2, c);
			}
			case TEAM -> {
				g.plate(x - 4, y - 6, 5, 5, 2.5F, c, c);
				g.plate(x - 7, y + 1, 11, 5, 2.5F, c, c);
				g.plate(x + 3, y - 4, 3.5F, 3.5F, 2, c, c);
				g.plate(x + 5, y + 1, 2, 4, 1, c, c);
			}
			case LABELS -> {
				g.line(x - 5, y + 5, x, y - 5, 2, c);
				g.line(x + 5, y + 5, x, y - 5, 2, c);
				g.rect(x - 3, y + 1, 6, 2, c);
			}
			case ADD -> {
				g.rect(x - 6, y - 1, 12, 2, c);
				g.rect(x - 1, y - 6, 2, 12, c);
			}
			case UNDO, REDO -> {
				int d = mark == Mark.UNDO ? 1 : -1;
				arrow(g, x - d * 3, y - 2, d == 1, c);
				g.rect(x - 5, y - 3, 10, 2, c);
				g.rect(x + 4 * d - 1, y - 2, 2, 8, c);
			}
		}
	}

	/** Dependency shafts use a plain line; direction is conveyed by the graph's left-to-right order. */
	static void route(OrbitalGeometry g, int x, int y, int ex, int ey, int ink, int start, int end, boolean focus) {
		float dx = ex - x;
		float dy = ey - y;
		float length = (float) Math.hypot(dx, dy);
		if (length < 1) {
			return;
		}
		float ux = dx / length;
		float uy = dy / length;
		float ax = x + ux * start * .8F;
		float ay = y + uy * start * .8F;
		float span = length - (start + end) * .8F;
		if (span <= 0) {
			return;
		}
		float bx = ax + ux * span;
		float by = ay + uy * span;
		float stroke = focus ? 2.5F : 1.5F;
		g.line(ax, ay, bx, by, stroke + 3, 0xAA080D14);
		g.line(ax, ay, bx, by, stroke, ink);
	}

	static void node(OrbitalGeometry g, Quest q, int x, int y, int r, boolean hover, boolean dim) {
		Frame shape = q.frame() == Frame.AUTO ? Frame.CIRCLE : q.frame();
		int edge = dim ? 0xFF444647 : QuestScreen.done(q) ? CHECK : !QuestScreen.open(q) ? LOCKED
			: q.fraction(QuestClient.view.progress()) > 0 ? ACCENT : NOT_STARTED;
		frame(g, shape, x, y, r + 1, BAR, BAR);
		frame(g, shape, x, y, r, edge, edge);
		frame(g, shape, x, y, r - Math.max(1, r / 7), hover ? 0xFF858788 : 0xFF555859, FACE);
	}

	static void overlay(OrbitalGeometry g, Quest q, int x, int y, int r, boolean dim, boolean hover) {
		int shade = dim ? 0xBE101213 : hover ? 0x36FFFFFF : QuestScreen.open(q) ? 0 : 0x66000000;
		if (shade != 0) {
			frame(g, q.frame() == Frame.AUTO ? Frame.CIRCLE : q.frame(), x, y, r, shade, shade);
		}
	}

	private static void frame(OrbitalGeometry g, Frame shape, int x, int y, float r, int top, int bottom) {
		if (shape == Frame.CIRCLE || shape == Frame.SQUARE) {
			g.plate(x - r, y - r, 2 * r, 2 * r, shape == Frame.CIRCLE ? r : 2, top, bottom);
		} else {
			polygon(g, shape, x, y, r, top, bottom);
		}
	}

	// A point-up regular hexagon has circumradius r and apothem sqrt(3) * r / 2.
	private static float halfWidth(Frame shape, float r) {
		return shape == Frame.HEXAGON ? r * (float) (Math.sqrt(3) / 2) : r;
	}

	static boolean contains(Frame shape, int r, double dx, double dy) {
		double w = halfWidth(shape, r);
		double x = Math.abs(dx);
		return x <= w && Math.abs(dy) <= (shape == Frame.HEXAGON ? r - x * r / (2 * w) : r);
	}

	static void selection(OrbitalGeometry g, Frame shape, int x, int y, int r, int ink) {
		if (shape == Frame.HEXAGON) {
			polygon(g, shape, x, y, r, ink, ink);
		} else {
			g.rounded(x - r, y - r, r * 2, r * 2, 5, 1.3F, ink, 0x60999999, 0x28999999);
		}
	}

	private static void polygon(OrbitalGeometry g, Frame shape, int x, int y, float r, int top, int bottom) {
		float w = halfWidth(shape, r);
		float f = shape == Frame.HEXAGON ? r * .5F : 0;
		g.ribbon(x - w, x, y - f, y - r, y + f, y + r, top, bottom);
		g.ribbon(x, x + w, y - r, y - f, y + r, y + f, top, bottom);
	}

	static void tick(OrbitalGeometry g, int x, int y) {
		for (int i = 0; i < 2; i++) {
			int ink = i == 0 ? 0xFF093D44 : CHECK;
			g.line(x - 5, y - 1, x - 1, y + 3, 4 - 2 * i, ink);
			g.line(x - 2, y + 3, x + 6, y - 5, 4 - 2 * i, ink);
		}
	}

	static void alert(OrbitalGeometry g, int x, int y) {
		g.plate(x - 5, y - 5, 10, 10, 5, 0xFFF8BD1C, 0xFF8A5A08);
		g.rect(x - 1, y - 3, 2, 4, WHITE);
		g.rect(x - 1, y + 2, 2, 1, WHITE);
	}

	static void badge(GuiGraphics graphics, Quest q, int x, int y, int r) {
		var g = OrbitalGeometry.widget(graphics, 0);
		if (QuestScreen.ready(q)) {
			alert(g, x + r - 2, y - r + 2);
		} else if (QuestScreen.done(q)) {
			tick(g, x + r - 3, y - r + 3);
		} else if (QuestScreen.open(q)) {
			double progress = q.fraction(QuestClient.view.progress());
			if (progress > 0) {
				int w = Math.min(20, r * 2 - 4);
				g.plate(x - w / 2 - 1, y + r - 2, w + 2, 4, 2, BAR, BAR);
				g.horizontal(x - w / 2, y + r - 1, (float) (progress * w), 2, ACCENT, CHECK);
			}
		}
		if (q.id().equals(QuestClient.view.pin())) {
			symbol(g, Mark.PIN, x - r + 2, y - r + 2, ACCENT);
		}
		g.finish();
	}
}
