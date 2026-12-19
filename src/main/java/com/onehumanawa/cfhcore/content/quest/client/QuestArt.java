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
		g.rounded(x - 10, y - 10, 20, 20, 10, 1, tint(ink, 160), 0xFF0B1729, 0xFF153749);
		for (int sign = -1; sign <= 1; sign += 2) {
			g.line(x + sign * 5, y - 5, x + sign * 7, y - 7, 1, ink);
			g.line(x + sign * 5, y + 5, x + sign * 7, y + 7, 1, ink);
		}
		g.ribbon(x - 13, x, y, y - 3, y, y + 3, ink, 0xFF3C718D);
		g.ribbon(x, x + 13, y - 3, y, y + 3, y, ink, 0xFF3C718D);
		g.ribbon(x - 3, x, y, y - 13, y, y + 13, 0xFFFFE7A5, QuestPage.GOLD);
		g.ribbon(x, x + 3, y - 13, y, y + 13, y, QuestPage.GOLD, 0xFFAC5E3B);
		g.plate(x - 1.5F, y - 1.5F, 3, 3, 1.5F, QuestPage.BASE, QuestPage.BASE);
	}

	static final int BORDER = 0xFF99734B;
	static final int BAR = 0xFF292626;
	static final int ACCENT = 0xFFFFCB78;
	static final int CHECK = 0xFF9CD997;
	static final int WHITE = DSPStyle.TEXT;

	enum Mark {
		PIN, CLAIM, INFO, EDIT, SEARCH, FILTER, FIT, CLOSE, TEAM, LABELS, ADD, UNDO, REDO
	}

	static void panel(GuiGraphics g, int x, int y, int w, int h) {
		var mesh = OrbitalGeometry.widget(g, 0);
		mesh.rounded(x, y, w, h, 3, 1, 0xFF181518, 0xFFB68A55, 0xFF785336);
		mesh.rounded(x + 2, y + 2, w - 4, h - 4, 2, 1, 0xFF302723, 0xFF49423E, 0xFF2B282A);
		mesh.finish();
	}

	static void rail(GuiGraphics graphics, int x, int y, int width, int height) {
		var g = OrbitalGeometry.widget(graphics, 0);
		g.rounded(x, y, width, height, 2, 1, 0xFF1B1716, 0xFF524840, BAR);
		for (int side : new int[]{x + 1, x + width - 3}) {
			g.rect(side, y + 1, 2, height - 2, BORDER);
			g.rect(side, y + 2, 1, height - 4, 0xFFDBAC67);
		}
		g.finish();
	}

	static void draftingTable(OrbitalGeometry g, int width, int height, int ox, int oy) {
		g.plate(0, 0, width, height, 0, 0xFF332F2D, 0xFF211F21);
		for (int x = Math.floorMod(ox, 32); x < width; x += 32) {
			g.rect(x, 0, 1, height, 0x0DFAD59E);
		}
		for (int y = Math.floorMod(oy, 32); y < height; y += 32) {
			g.rect(0, y, width, 1, 0x0DFAD59E);
			for (int x = Math.floorMod(ox, 128); x < width && Math.floorMod(y - oy, 128) == 0; x += 128) {
				g.rect(x - 3, y, 7, 1, 0x528E745B);
				g.rect(x, y - 3, 1, 7, 0x528E745B);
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

	/** A dark keyline keeps the directional shafts distinct from the drafting grid. */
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
		g.line(ax, ay, bx, by, stroke + 2, 0xFF191619);
		g.line(ax, ay, bx, by, stroke, ink);
		if (span > 8) {
			float size = Math.min(4, span * .23F);
			float cx = ax + ux * (span + size) * .5F;
			float cy = ay + uy * (span + size) * .5F;
			g.line(cx - size * (ux + uy), cy - size * (uy - ux), cx, cy, stroke, ink);
			g.line(cx - size * (ux - uy), cy - size * (uy + ux), cx, cy, stroke, ink);
		}
	}

	static void node(OrbitalGeometry g, Quest q, int x, int y, int r, boolean hover, boolean dim) {
		boolean done = QuestScreen.done(q);
		boolean open = QuestScreen.open(q);
		Frame shape = q.frame() == Frame.AUTO ? Frame.CIRCLE : q.frame();
		boolean brass = shape == Frame.DIAMOND || shape == Frame.HEXAGON;
		int edge = dim ? 0xFF6A6058 : hover ? 0xFFFFEDAE : done ? CHECK : open ? ACCENT
			: brass ? 0xFFBF8B53 : 0xFF948B81;
		int shadow = done ? 0xFF436651 : brass ? 0xFF80502D : 0xFF504A4A;
		int top = hover ? 0xFF846543 : done ? 0xFF415447 : open ? 0xFF554437 : 0xFF38363A;
		float bevel = r >= 12 ? 3 : 2;
		frame(g, shape, x, y + 1, r + 1, 0xFF171416, 0xFF171416);
		frame(g, shape, x, y, r, edge, shadow);
		frame(g, shape, x, y, r - bevel, 0xFF211E20, 0xFF716050);
		frame(g, shape, x, y, r - bevel - 1, top, 0xFF282426);
		if (r >= 12 && brass) {
			for (int sign = -1; sign <= 1; sign += 2) {
				int dx = x + sign * (r - 2);
				g.rect(dx - 1, y - 1, 2, 2, 0xFF503525);
				g.rect(dx - 1, y - 1, 1, 1, 0xFFFFE9AA);
			}
		}
		if (hover) {
			corners(g, x, y, r + 3, ACCENT);
		}
	}

	private static void frame(OrbitalGeometry g, Frame shape, int x, int y, float r, int top, int bottom) {
		if (shape == Frame.CIRCLE || shape == Frame.SQUARE) {
			g.plate(x - r, y - r, 2 * r, 2 * r, shape == Frame.CIRCLE ? r : 2, top, bottom);
		} else {
			polygon(g, shape, x, y, r, top, bottom);
		}
	}

	private static void polygon(OrbitalGeometry g, Frame shape, int x, int y, float r, int top, int bottom) {
		float f = shape == Frame.HEXAGON ? r * .56F : 0;
		g.ribbon(x - r, x, y - f, y - r, y + f, y + r, top, bottom);
		g.ribbon(x, x + r, y - r, y - f, y + r, y + f, top, bottom);
	}

	static void tick(OrbitalGeometry g, int x, int y) {
		for (int i = 0; i < 2; i++) {
			int ink = i == 0 ? 0xFF093D44 : CHECK;
			g.line(x - 5, y - 1, x - 1, y + 3, 4 - 2 * i, ink);
			g.line(x - 2, y + 3, x + 6, y - 5, 4 - 2 * i, ink);
		}
	}

	static void alert(OrbitalGeometry g, int x, int y) {
		g.plate(x - 5, y - 5, 10, 10, 5, 0xFFFFAD72, 0xFFE85169);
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
