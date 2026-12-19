package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;

/** The unpinned drawer overlays the map without changing the camera or its hit coordinates. */
final class QuestRail {
	private record Entry(String name, ItemStack icon, int size, int complete, boolean ready) {}

	private final List<Entry> entries = new ArrayList<>();
	private final QuestScreen screen;
	private int x, y, w, h, first, rows, total;
	private String selected;
	private static final int STEP = 18;
	static final int EDGE = 20;
	private boolean revealed;
	private static boolean pinned;

	int width() {
		return Math.clamp(screen.width / 4, 104, 172);
	}

	int reserved() {
		return pinned ? width() : EDGE;
	}

	void track(int mx, int my) {
		revealed = mx >= 0 && my >= 0 && mx < (revealed ? width() : EDGE);
	}

	int visibleWidth() {
		return pinned || revealed ? width() : EDGE;
	}

	boolean covers(double mx) {
		return mx < visibleWidth();
	}

	boolean toggle(double mx, double my) {
		if (pinned || revealed) {
			if (my < 19 && mx >= w - EDGE && mx < w) {
				pinned = !pinned;
				revealed = false;
				return true;
			}
		}
		return false;
	}

	QuestRail(QuestScreen screen) {
		this.screen = screen;
	}

	void layout(int x, int y, int h, String section, List<Quest> all) {
		this.x = x;
		this.y = y;
		this.w = width();
		this.h = h;
		rows = Math.max(1, (h - (screen.editing() ? 40 : 21)) / STEP);
		boolean changed = !section.equals(selected);
		selected = section;
		entries.clear();
		Map<String, List<Quest>> groups = new LinkedHashMap<>();
		total = all.size();
		for (var entry : QuestClient.book.chapters()) {
			groups.put(entry.id(), new ArrayList<>());
		}
		for (var q : all) {
			groups.computeIfAbsent(q.chapter(), key -> new ArrayList<>()).add(q);
		}
		groups.forEach((name, quests) -> {
			if (changed && name.equals(section)) {
				first = entries.size() - rows / 2;
			}
			int count = (int) quests.stream().filter(QuestScreen::done).count();
			entries.add(new Entry(name, QuestPage.icon(QuestClient.book.chapter(name).icon()), quests.size(), count,
				quests.stream().anyMatch(QuestScreen::ready)));
		});
		scroll(0);
	}

	void scroll(int delta) {
		first = Math.clamp(first + delta, 0, Math.max(0, entries.size() - rows));
	}

	String neighbour(int step) {
		for (int i = 0; i < entries.size(); i++) {
			if (entries.get(i).name.equals(selected)) {
				return entries.get(Math.floorMod(i + step, entries.size())).name;
			}
		}
		return selected;
	}

	private int row(double mx, double my) {
		if (!(pinned || revealed) || mx < x || mx >= x + w || my < y + 19 || my >= y + 19 + rows * STEP) {
			return -1;
		}
		return first + (int) (my - y - 19) / STEP;
	}

	String at(double mx, double my) {
		int i = row(mx, my);
		return i < 0 || i >= entries.size() ? null : entries.get(i).name;
	}

	boolean add(double mx, double my) {
		return screen.editing() && (pinned || revealed) && mx >= x && mx < x + w && my >= y + h - STEP && my < y + h;
	}

	void paint(GuiGraphics g, int mx, int my) {
		var font = Minecraft.getInstance().font;
		if (!pinned && !revealed) {
			QuestArt.rail(g, x, y, EDGE, h);
			var geo = OrbitalGeometry.widget(g, 0);
			QuestArt.arrow(geo, x + EDGE / 2, y + h / 2, false, QuestArt.WHITE);
			geo.finish();
			return;
		}
		QuestArt.panel(g, x, y, w, h);
		g.fill(x + 1, y + 18, x + w, y + 19, QuestArt.BORDER);
		g.renderItem(QuestPage.icon("minecraft:book"), x + 2, y + 1);
		screen.line(g, QuestPage.t("journal"), x + 20, y + 5, w - 41, QuestArt.WHITE);
		boolean overPin = mx >= w - EDGE && mx < w && my >= y && my < y + 19;
		var geo = OrbitalGeometry.widget(g, 0);
		QuestArt.symbol(geo, QuestArt.Mark.PIN, x + w - 10, y + 9,
			overPin ? QuestArt.WHITE : pinned ? 0xFFFFC641 : QuestArt.ACCENT);
		geo.finish();
		if (screen.editing()) {
			screen.line(g, QuestPage.t("chapter.add"), x + 6, y + h - 14, w - 10,
				add(mx, my) ? QuestArt.WHITE : QuestArt.ACCENT);
		}
		Component tip = null;
		if (mx >= x && mx < x + w && my >= y && my < y + 19) {
			tip = overPin ? QuestPage.t(pinned ? "sidebar.release" : "sidebar") :
				QuestPage.t("progress", QuestClient.done.size(), total);
		}
		int hover = row(mx, my);
		int last = Math.min(first + rows, entries.size());
		for (int i = first; i < last; i++) {
			var entry = entries.get(i);
			int row = y + 19 + STEP * (i - first);
			boolean active = entry.name.equals(selected);
			int ink = entry.size > 0 && entry.complete == entry.size ? QuestArt.CHECK : active ? QuestArt.ACCENT : QuestPage.DIM;
			if (i == hover || active) {
				geo = OrbitalGeometry.widget(g, 0);
				geo.rounded(x + 2, row, w - 4, STEP, 2, 1,
					i == hover ? QuestArt.ACCENT : 0x60999999,
					i == hover ? 0x28999999 : 0x60999999, 0x101212);
				geo.finish();
			}
			g.pose().pushPose();
			g.pose().translate(x + 4, row + 3, 0);
			g.pose().scale(.75F, .75F, 1);
			g.renderItem(entry.icon, 0, 0);
			g.pose().popPose();
			if (entry.size > 0) {
				int start = x + 20;
				int length = w - 38;
				g.fill(start, row + 15, start + length, row + 16, QuestArt.BAR);
				g.fill(start, row + 15, start + length * entry.complete / entry.size, row + 16, QuestArt.CHECK);
			}
			var name = QuestPage.chapterName(entry.name);
			screen.line(g, name, x + 21, row + 5, w - 40, ink);
			if (entry.ready || entry.size == 0) {
				geo = OrbitalGeometry.widget(g, 0);
				if (entry.ready) {
					QuestArt.alert(geo, x + w - 10, row + 9);
				} else {
					QuestArt.symbol(geo, QuestArt.Mark.CLOSE, x + w - 10, row + 9, QuestArt.LOCKED);
				}
				geo.finish();
			}
			if (hover == i) {
				var text = name.copy().append("    " + entry.complete + "/" + entry.size);
				String subtitle = QuestClient.book.chapter(entry.name).subtitle();
				if (!subtitle.isBlank()) {
					text.append("  /  ").append(QuestPage.label(subtitle));
				}
				tip = text;
			}
		}
		if (entries.size() > rows) {
			int start = y + 19 + first * rows * STEP / entries.size();
			g.fill(x + w - 3, start, x + w - 1, start + Math.max(3, rows * rows * STEP / entries.size()), QuestArt.ACCENT);
		}
		if (tip != null) {
			g.renderComponentTooltip(font, List.of(tip), mx, my);
		}
	}
}
