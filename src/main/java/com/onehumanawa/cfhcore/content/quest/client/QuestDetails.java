package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import com.onehumanawa.cfhcore.compat.emi.client.QuestRecipes;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.interfaceui.client.Projection;
import com.onehumanawa.cfhcore.content.quest.QuestBook;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Goal;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Kind;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;

import static com.onehumanawa.cfhcore.content.quest.client.QuestPage.icon;
import static com.onehumanawa.cfhcore.content.quest.client.QuestPage.label;
import static com.onehumanawa.cfhcore.content.quest.client.QuestPage.t;
import static com.onehumanawa.cfhcore.content.quest.client.QuestPage.view;

/** Keep the title and action icons fixed while the description scrolls independently. */
final class QuestDetails {
	private static final int HEADER = 18;
	private static final int SLOT = 23;
	private static final int LINE = 11;
	private static final int ROW = 16;
	private static final int GOLD = QuestPage.GOLD;
	private static final int MUTED = QuestPage.DIM;

	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private final QuestScreen page;
	private final List<Hit> edits = new ArrayList<>();
	private final List<Hit> hits = new ArrayList<>();
	private List<Quest> parents = List.of();
	private List<Quest> children = List.of();
	private List<Quest> menu = List.of();
	private List<FormattedCharSequence> lines = List.of();
	private int scroll, limit, slots, columns, mx, my;
	private int menuX, menuY, menuWidth, visible, first;
	private List<Component> tips = List.of();
	boolean help;

	QuestDetails(QuestScreen page) {
		this.page = page;
	}

	void reset() {
		help = false;
		scroll = 0;
		hits.clear();
		edits.clear();
		dismiss();
	}

	boolean dismiss() {
		if (menu.isEmpty()) {
			return false;
		}
		menu = List.of();
		return true;
	}

	void scroll(double delta) {
		if (delta == 0) {
			return;
		}
		if (!menu.isEmpty()) {
			first = Math.clamp(first + (delta > 0 ? -1 : 1), 0, Math.max(0, menu.size() - visible));
		} else {
			scroll = Math.clamp(scroll - (int) Math.round(delta * LINE * 2), 0, limit);
		}
	}

	boolean clickMenu(double mx, double my, int button) {
		if (menu.isEmpty()) {
			return false;
		}
		int index = row(mx, my);
		Quest target = index < 0 ? null : menu.get(index);
		dismiss();
		if (target != null && button == 0) {
			page.jump(target.id());
		}
		return true;
	}

	void click(double mx, double my, int button) {
		for (Hit hit : button == 1 ? edits : hits) {
			if (hit.contains(mx, my)) {
				hit.action.run();
				return;
			}
		}
	}

	int preferredHeight(Quest q, int width, boolean editing) {
		hits.clear();
		edits.clear();
		var book = QuestClient.book;
		parents = q.requires().stream().map(book::get).toList();
		children = book.quests().stream().filter(next -> next.requires().contains(q.id())).toList();
		columns = Math.max(1, (width / 2 - 8) / SLOT);
		int count = Math.max(goalSlots(q, editing), rewardSlots(q, editing));
		slots = 20 + SLOT * Math.ceilDiv(count, columns);
		lines = q.description().isBlank() ? List.of() : Minecraft.getInstance().font.split(label(q.description()), width - 13);
		return HEADER + slots + (editing ? 20 : 1) + (lines.isEmpty() ? 0 : 9 + lines.size() * LINE);
	}

	void showKeys(GuiGraphics g, int width, int height, boolean editing) {
		var font = Minecraft.getInstance().font;
		int w = Math.min(width - 52, 260);
		var text = font.split(t(editing ? "batch.keys" : "keys.body"), w - 18);
		int h = 28 + LINE * text.size();
		int x = (width - w) / 2, y = (height - h) / 2;
		g.pose().pushPose();
		g.pose().translate(0, 0, 240);
		g.fill(0, 0, width, height, 0x88000000);
		QuestArt.panel(g, x, y, w, h);
		g.drawCenteredString(font, t("keys"), width / 2, y + 6, QuestArt.ACCENT);
		y += 22;
		for (var line : text) {
			g.drawString(font, line, x + 9, y, QuestArt.WHITE, false);
			y += LINE;
		}
		g.pose().popPose();
	}

	void paint(GuiGraphics g, Quest q, int left, int top, int width, int height, int mx, int my, boolean editing) {
		hits.clear();
		edits.clear();
		if (q == null) {
			return;
		}
		this.mx = menu.isEmpty() ? mx : -1;
		this.my = my;
		tips = List.of();
		int center = left + width / 2, right = left + width;
		int y = top + HEADER, base = y + slots;
		var font = Minecraft.getInstance().font;
		QuestArt.panel(g, left, top, width, height);
		var headings = OrbitalGeometry.widget(g, 0);
		headings.beam(left + 3, y, width - 6, 1, QuestArt.BORDER);
		headings.glow(left + width * .25F, y + 7, width * .24F, 9, 0x235CEEFF);
		headings.glow(left + width * .75F, y + 7, width * .24F, 9, 0x24FFBF76);
		headings.beam(left + 3, base, width - 6, 1, QuestArt.BORDER);
		headings.finish();
		g.renderItem(icon(q.icon()), left + 2, top + 1);
		String title = page.trim(label(q.title()), width - 72);
		g.drawCenteredString(font, title, center, top + 5, QuestArt.WHITE);
		if (this.mx >= left && this.mx < right - 34 && my >= top && my < y) {
			var status = t(QuestScreen.status(q)).copy().append("  " + (int) (q.fraction(view().progress()) * 100) + "%");
			tips = List.of(label(q.title()), status);
		}
		int a = (left + center) / 2, b = (center + right) / 2;
		g.drawCenteredString(font, t("tasks.tab"), a, y + 5, QuestArt.ACCENT);
		g.drawCenteredString(font, t("rewards.tab"), b, y + 5, GOLD);
		navigate(g, parents, left + 8, y + 9, true);
		navigate(g, children, right - 8, y + 9, false);
		y += 17;
		int goals = goalSlots(q, editing);
		for (int i = 0; i < goals; i++) {
			int x = slotX(a, i, goals), sy = y + SLOT * (i / columns);
			boolean add = i == q.goals().size();
			if (!add) {
				goal(g, q, i, x, sy, editing);
			}
			if (editing) {
				editable(g, q, true, add ? -1 : i, x, sy);
			}
		}
		int count = rewardSlots(q, editing);
		for (int i = 0; i < count; i++) {
			int x = slotX(b, i, count), sy = y + SLOT * (i / columns);
			if (i >= q.rewards().size() + (q.xp() > 0 ? 1 : 0)) {
				editable(g, q, false, -1, x, sy);
				continue;
			}
			if (i == q.rewards().size()) {
				reward(g, q, icon("minecraft:experience_bottle"), t("xp.value", q.xp()), q.xp(), x, sy, editing);
			} else {
				var reward = q.rewards().get(i);
				var stack = icon(reward.item());
				reward(g, q, stack, stack.getHoverName(), reward.count(), x, sy, editing);
			}
			if (editing) {
				editable(g, q, false, i, x, sy);
			}
		}
		if (count == 0) {
			g.drawCenteredString(font, t("reward.none"), b, y + 5, 0xFF9196A0);
		}
		prose(g, left, base, width, top + height - (editing ? 20 : 1));
		if (!menu.isEmpty()) {
			dropdown(g, q, mx, my);
		}
		if (!tips.isEmpty()) {
			g.renderComponentTooltip(font, tips, mx, my);
		}
	}

	private void prose(GuiGraphics g, int x, int y, int w, int bottom) {
		if (lines.isEmpty()) {
			return;
		}
		int h = bottom - y - 9;
		limit = Math.max(0, lines.size() * LINE - h);
		scroll = Math.min(scroll, limit);
		g.enableScissor(x + 1, y + 3, x + w - 1, bottom - 2);
		int firstLine = scroll / LINE;
		for (int i = firstLine; i < lines.size(); i++) {
			int ty = y + 6 + i * LINE - scroll;
			if (ty >= bottom) {
				break;
			}
			g.drawString(Minecraft.getInstance().font, lines.get(i), x + 5, ty, QuestArt.WHITE, false);
		}
		g.disableScissor();
		if (limit > 0) {
			int thumb = Math.max(8, h * h / (h + limit));
			int ty = y + 5 + scroll * (h - thumb) / limit;
			g.fill(x + w - 4, ty, x + w - 2, ty + thumb, QuestArt.ACCENT);
		}
	}

	private int goalSlots(Quest q, boolean edit) {
		return q.goals().size() + (edit && q.goals().size() < QuestBook.MAX_GOALS ? 1 : 0);
	}

	private int rewardSlots(Quest q, boolean edit) {
		boolean add = edit && (q.rewards().size() < QuestBook.MAX_REWARDS || q.xp() == 0);
		return q.rewards().size() + (q.xp() > 0 ? 1 : 0) + (add ? 1 : 0);
	}

	private void editable(GuiGraphics g, Quest q, boolean goal, int index, int x, int y) {
		var hit = new Hit(x - 2, y - 2, 20, 20, () -> page.slotMenu(q, goal, index, x + 12, y + 8));
		edits.add(hit);
		if (index < 0) {
			hits.add(hit);
			g.fill(x, y, x + 16, y + 16, hit.contains(mx, my) ? 0x6077EEFF : 0x303C9EB5);
			g.drawCenteredString(Minecraft.getInstance().font, "+", x + 8, y + 4, QuestArt.ACCENT);
		}
		if (hit.contains(mx, my)) {
			if (index < 0) {
				tips = List.of(t("add"));
			} else {
				tips = new ArrayList<>(tips);
				tips.add(t("slot.hint"));
			}
		}
	}

	private int slotX(int mid, int i, int count) {
		int n = Math.min(columns, count - i / columns * columns);
		return mid + (2 * (i % columns) - n + 1) * SLOT / 2 - 8;
	}

	private void navigate(GuiGraphics g, List<Quest> list, int x, int y, boolean left) {
		Hit hit = new Hit(x - 7, y - 7, 14, 14, () -> {
			menu = list;
			first = 0;
			menuWidth = Math.min(page.width - 12, 218);
			menuX = Math.clamp(left ? x - 7 : x + 7 - menuWidth, 5, page.width - 5 - menuWidth);
			visible = Math.min(list.size(), Math.min(9, (page.height - 10) / ROW));
			menuY = Math.min(y + 8, page.height - visible * ROW - 5);
		});
		boolean hot = hit.contains(mx, my);
		var geo = OrbitalGeometry.widget(g, 0);
		QuestArt.arrow(geo, x, y, left, list.isEmpty() ? 0xFF616673 : hot ? QuestArt.WHITE : MUTED);
		geo.finish();
		if (!list.isEmpty()) {
			hits.add(hit);
		}
		if (hot) {
			tips = List.of(t(left ? "links" : "next").copy().append("  " + list.size()));
		}
	}

	private int row(double x, double y) {
		if (x < menuX || x >= menuX + menuWidth || y < menuY || y >= menuY + visible * ROW) {
			return -1;
		}
		return first + (int) (y - menuY) / ROW;
	}

	private void dropdown(GuiGraphics g, Quest q, int mx, int my) {
		g.pose().pushPose();
		g.pose().translate(0, 0, 190);
		g.fill(0, 0, page.width, page.height, 0x66000000);
		QuestArt.panel(g, menuX - 1, menuY - 1, menuWidth + 2, visible * ROW + 2);
		int hover = row(mx, my);
		for (int i = first; i < first + visible; i++) {
			Quest entry = menu.get(i);
			int y = menuY + ROW * (i - first);
			var text = label(entry.title()).copy();
			if (!entry.chapter().equals(q.chapter())) {
				text.append("  [").append(QuestPage.chapterName(entry.chapter())).append("]");
			}
			if (hover == i) {
				var light = OrbitalGeometry.widget(g, 0);
				Projection.selection(light, menuX, y, menuWidth, ROW, QuestArt.ACCENT);
				light.finish();
				if (Minecraft.getInstance().font.width(text) > menuWidth - 10) {
					tips = List.of(text);
				}
			}
			page.line(g, text, menuX + 4, y + 4, menuWidth - 10, QuestScreen.done(entry) ? QuestArt.CHECK : QuestArt.WHITE);
		}
		if (menu.size() > visible) {
			int y = menuY + first * visible * ROW / menu.size();
			g.fill(menuX + menuWidth - 2, y, menuX + menuWidth, y + Math.max(3, visible * visible * ROW / menu.size()), GOLD);
		}
		g.pose().popPose();
	}

	private void reward(GuiGraphics g, Quest q, ItemStack stack, Component name, int count, int x, int y, boolean edit) {
		boolean paid = view().claimed().contains(q.id());
		boolean ready = !edit && QuestScreen.ready(q);
		Hit hit = new Hit(x - 2, y - 2, 20, 20, () -> QuestClient.send("claim", q.id(), ""));
		if (ready) {
			hits.add(hit);
		}
		if (hit.contains(mx, my)) {
			g.fill(x - 2, y - 2, x + 18, y + 18, 0x3877EEFF);
			tips = List.of(name, t(paid ? "claimed" : ready ? "reward.claim" : "personal"));
		}
		g.renderItem(stack, x, y);
		amount(g, Integer.toString(count), x, y, paid);
	}

	private void goal(GuiGraphics g, Quest q, int index, int x, int y, boolean edit) {
		var goal = q.goals().get(index);
		int n = goal.value(q.id(), view().progress());
		boolean complete = n >= goal.count();
		boolean check = goal.type() == Kind.CHECK;
		boolean action = !edit && !complete && QuestScreen.open(q) && (check || goal.type() == Kind.SUBMIT);
		boolean item = goal.type().item() && !goal.target().startsWith("#");
		var stack = icon(item ? goal.target() : q.icon());
		boolean recipe = !edit && !action && !check && (item || goal.type() == Kind.SIGNAL) && QuestRecipes.available();
		Hit hit = new Hit(x - 2, y - 2, 20, 20, () -> {
			if (action) {
				contribute(q, index, goal, goal.count() - n);
			} else if (recipe) {
				QuestRecipes.open(stack);
			}
		});
		if (action || recipe) {
			hits.add(hit);
		}
		if (hit.contains(mx, my)) {
			g.fill(x - 2, y - 2, x + 18, y + 18, 0x3877EEFF);
			var kind = t(action ? "do." + QuestPage.kind(goal.type()) : QuestPage.kind(goal.type()));
			var name = check ? t("check") : QuestPage.target(goal);
			tips = new ArrayList<>();
			tips.add(name.copy().append("   " + n + "/" + goal.count()));
			tips.add(complete ? t("done") : !QuestScreen.open(q) ? t("locked") : kind);
			if (recipe) {
				tips.add(t("recipe"));
			}
		}
		if (check) {
			var geo = OrbitalGeometry.widget(g, 0);
			int c = complete ? QuestArt.CHECK : action ? GOLD : MUTED;
			geo.line(x + 1, y + 8, x + 6, y + 13, 3, c);
			geo.line(x + 5, y + 13, x + 15, y + 3, 3, c);
			geo.finish();
		} else {
			g.renderItem(stack, x, y);
			amount(g, goal.count() == 1 ? "" : n + "/" + goal.count(), x, y, complete);
		}
	}

	private void amount(GuiGraphics g, String text, int x, int y, boolean done) {
		g.pose().pushPose();
		g.pose().translate(x + 17, y + 13, 180);
		if (done) {
			var geo = OrbitalGeometry.widget(g, 0);
			QuestArt.tick(geo, -2, -12);
			geo.finish();
		}
		if (!text.isEmpty()) {
			var font = Minecraft.getInstance().font;
			float scale = Math.min(.75F, 21F / font.width(text));
			g.pose().scale(scale, scale, 1);
			g.drawString(font, text, -font.width(text), 0, QuestArt.WHITE);
		}
		g.pose().popPose();
	}

	private void contribute(Quest q, int index, Goal goal, int remaining) {
		Runnable send = () -> QuestClient.send("goal", q.id(), Integer.toString(index));
		if (goal.type() == Kind.CHECK) {
			send.run();
		} else {
			page.confirm(t("submit"), t("submit.info", remaining, QuestPage.target(goal)), send);
		}
	}
}
