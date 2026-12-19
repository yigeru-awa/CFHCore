package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.quest.QuestBook;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Chapter;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Frame;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Goal;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Kind;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;
import com.onehumanawa.cfhcore.content.quest.client.QuestArt.Mark;
import com.onehumanawa.cfhcore.content.quest.client.QuestDropdown.Choice;

/** Full-screen dependency map with a modal quest page. Model coordinates are grid cells. */
final class QuestScreen extends QuestPage {
	private static final int[] SCALES = {35, 50, 65, 80, 100, 120, 145, 175, 210};
	private static final int NORMAL = 4;
	private static final int FOOTER = 1;
	private static boolean names;
	private static final String[] FILTERS = {"all", "active", "claim", "done", "locked"};
	private final QuestHistory history = new QuestHistory();
	private final QuestRail contents = new QuestRail(this);
	private final QuestDetails details = new QuestDetails(this);
	private List<Quest> chapter = List.of();

	private final QuestBookmark bookmark = new QuestBookmark(Minecraft.getInstance());
	private QuestBookmark.Position resume;
	private String selected, moving;
	private boolean carrying;
	private final Set<String> batch = new LinkedHashSet<>();
	private final List<Button> batchTools = new ArrayList<>();
	private List<Quest> clipboard = List.of();
	private List<String> pasted = List.of();
	private boolean marquee;
	private int startX, startY;
	private int dragOriginX, dragOriginY;
	private int shownCount;
	private String section = "";
	private boolean editing, panning;
	private int mapX, mapY, mapW, mapH, rail, zoom = NORMAL;
	private double originX, originY, grabX, grabY;
	private int dragX, dragY;
	private boolean placed, expanded;
	private String linking;
	private int filter, pane;
	private int sheetTop, sheetHeight;
	private final List<String> visited = new ArrayList<>();

	QuestScreen(Screen parent) {
		super(parent, "title");
		selected = view().pin();
		resume = bookmark.load();
		if (resume != null && book().chapter(resume.chapter()) != null) {
			section = resume.chapter();
			var last = book().get(resume.quest());
			selected = last != null && section.equals(last.chapter()) ? last.id() : "";
			names = resume.labels();
		} else {
			resume = null;
		}
	}

	@Override
	public void removed() {
		if (placed && !section.isEmpty()) {
			bookmark.save(new QuestBookmark.Position(section, selected, zoom, names,
				(mapW * .5 - originX) / pitch(), (centerY() - originY) / rise()));
		}
		super.removed();
	}

	private static QuestBook book() {
		return QuestClient.book;
	}

	static boolean done(Quest q) {
		return QuestClient.done.contains(q.id());
	}

	static boolean open(Quest q) {
		return QuestClient.done.containsAll(q.requires());
	}

	static boolean ready(Quest q) {
		return done(q) && q.pays() && !view().claimed().contains(q.id());
	}

	static int color(Quest q) {
		return ready(q) ? GOLD : done(q) ? QuestArt.CHECK : open(q) ? TEXT : DIM;
	}

	static String status(Quest q) {
		return ready(q) ? "claim" : done(q) ? "done" : open(q) ? "active" : "locked";
	}

	@Override
	protected void init() {
		menu.clear();
		targetField = null;
		left = top = 0;
		span = right = width;
		bottom = height;
		history.reconcile();
		editing &= view().editor();
		if (!editing) {
			clipboard = List.of();
		}
		mapX = contents.reserved();
		mapW = right - mapX - QuestRail.EDGE;
		mapY = editing ? 24 : 1;
		marquee = false;
		batchTools.clear();
		shownCount = -1;
		mapH = bottom - mapY;
		moving = null;
		carrying = false;
		linking = null;
		panning = false;
		var all = book().quests();
		Quest q = book().get(selected);
		if (q == null && book().chapter(section) == null) {
			expanded = false;
			q = all.stream().filter(item -> item.chapter().equals(section) && placed).findFirst()
				.or(() -> all.stream().filter(QuestScreen::ready).findFirst())
				.or(() -> all.stream().filter(item -> open(item) && !done(item)).findFirst())
				.or(() -> all.stream().findFirst()).orElse(null);
			selected = q == null ? "" : q.id();
		}
		if (q == null) {
			expanded = false;
			if (book().chapter(section) == null) {
				section = book().chapters().isEmpty() ? "" : book().chapters().getFirst().id();
			}
		}
		String nextSection = q == null ? section : q.chapter();
		if (!editing || !section.equals(nextSection)) {
			batch.clear();
		}
		batch.removeIf(id -> book().get(id) == null || !book().get(id).chapter().equals(nextSection));
		if (!section.equals(nextSection)) {
			section = nextSection;
			placed = false;
		}
		chapter = all.stream().filter(entry -> entry.chapter().equals(section)).toList();
		contents.layout(left, top, bottom - top, section, all);
		if (resume != null) {
			zoom = Math.clamp(resume.zoom(), 0, SCALES.length - 1);
			originX = mapW * .5 - resume.x() * pitch();
			originY = centerY() - resume.y() * rise();
			placed = true;
			resume = null;
		}
		if (!placed) {
			fit();
			if (q != null) {
				reveal(q);
			}
		}
		if (expanded && q != null) {
			sheet(q);
		} else {
			bar(all);
		}
	}

	private static final class JournalButton extends Button {
		private final Mark symbol;
		private final int color;
		private final boolean alert;

		JournalButton(int x, int y, int w, Component title, Mark symbol, int color, boolean alert, Runnable action) {
			super(x, y, w, 16, title, b -> action.run(), DEFAULT_NARRATION);
			this.symbol = symbol;
			this.color = color;
			this.alert = alert;
		}

		@Override
		protected void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
			g.pose().pushPose();
			g.pose().translate(0, 0, 225);
			boolean hot = active && isHoveredOrFocused();
			int x = getX(), y = getY(), w = getWidth();
			if (hot || symbol == null) {
				var face = OrbitalGeometry.widget(g, 0);
				face.rounded(x, y, w, height, 2, 1, hot ? QuestArt.ACCENT : 0xFF3A4B60,
					hot ? 0xFF24384D : 0xFF1A2431, 0xFF111823);
				face.finish();
			}
			int ink = !active ? 0xFF626874 : hot ? QuestArt.WHITE : color;
			if (symbol != null) {
				var geo = OrbitalGeometry.widget(g, 0);
				QuestArt.symbol(geo, symbol, x + w / 2, y + 8, ink);
				if (alert) {
					QuestArt.alert(geo, x + w / 2 + 4, y + 5);
				}
				geo.finish();
			} else {
				var font = Minecraft.getInstance().font;
				String text = font.plainSubstrByWidth(getMessage().getString(), w - 5);
				g.drawCenteredString(font, text, x + w / 2, y + 4, ink);
			}
			g.pose().popPose();
		}
	}

	@Override
	Button button(int x, int y, int w, Component text, Runnable action) {
		var widget = addRenderableWidget(new JournalButton(x, y, w, text, null, QuestArt.WHITE, false, action));
		if (font.width(text) > w - 5) {
			widget.setTooltip(Tooltip.create(text));
		}
		return widget;
	}

	private Button tool(int x, int y, Mark symbol, Component text, int color, boolean alert, Runnable action) {
		var widget = addRenderableWidget(new JournalButton(x, y, 16, text, symbol, color, alert, action));
		widget.setTooltip(Tooltip.create(text));
		return widget;
	}

	private void bar(List<Quest> all) {
		int x = right - 18;
		int cyan = QuestArt.ACCENT;
		int rewards = (int) all.stream().filter(QuestScreen::ready).count();
		tool(x, 2, Mark.CLAIM, t("collect", rewards), cyan, rewards > 0,
			() -> QuestClient.send("collect", "", "")).active = rewards > 0;
		boolean pinned = book().get(view().pin()) != null;
		tool(x, 19, Mark.PIN, t(pinned ? "pin.locate" : "pin.pick"), pinned ? GOLD : cyan, false,
			() -> {
				if (pinned) {
					jump(view().pin());
				} else {
					choosePin();
				}
			});
		tool(x, 36, Mark.INFO, t("keys"), cyan, false, this::help);
		tool(x, 53, Mark.SEARCH, t("search.tip"), cyan, false, this::search);
		tool(x, 70, Mark.FILTER, t("filter").copy().append(" / ").append(t(FILTERS[filter])),
			filter == 0 ? cyan : GOLD, false, this::filters);
		tool(x, 87, Mark.LABELS, t("labels"), names ? GOLD : cyan, false, this::labels);
		tool(x, 104, Mark.FIT, t("fit").copy().append("  " + SCALES[zoom] + "%"), cyan, false, this::reset);
		if (editing) {
			toolbar();
			tool(x, bottom - 95, Mark.ADD, t("new"), QuestArt.CHECK, false, () -> draft(null));
			tool(x, bottom - 78, Mark.UNDO, t("undo"), cyan, false, () -> travel(false));
			tool(x, bottom - 61, Mark.REDO, t("redo"), cyan, false, () -> travel(true));
		}
		if (view().editor()) {
			tool(x, bottom - 43, Mark.EDIT, t("edit.tip"), editing ? GOLD : cyan, false, this::toggleEdit);
		}
		boolean invite = !view().invitations().isEmpty();
		tool(x, bottom - 19, Mark.TEAM, t(invite ? "team.new" : "team"), cyan, invite,
			() -> minecraft.setScreen(new TeamScreen(this)));
	}

	private void toolbar() {
		String[] commands = {"all", "copy", "paste", "layout", "delete"};
		int w = Math.min(70, (mapW - 10) / commands.length);
		for (int i = 0; i < commands.length; i++) {
			String action = commands[i];
			var b = button(mapX + 5 + i * w, 4, w - 2, "batch." + action, () -> command(action));
			b.setTooltip(Tooltip.create(t("batch." + action + ".tip")));
			batchTools.add(b);
		}
	}

	private List<Quest> selection() {
		return chapter.stream().filter(q -> batch.contains(q.id())).toList();
	}

	private void command(String action) {
		command(action, gx(mapX + mapW * .5), gy(mapY + centerY()));
	}

	private void command(String action, int cellX, int cellY) {
		try {
			QuestBook.require(!history.busy(), "busy");
			if (action.equals("all")) {
				batch.clear();
				chapter.stream().filter(this::matches).map(Quest::id).forEach(batch::add);
				return;
			}
			if (action.equals("paste") || action.equals("pasteDetached")) {
				filter = 0;
				String destination = section.isEmpty() && !clipboard.isEmpty() ? clipboard.getFirst().chapter() : section;
				var source = action.equals("pasteDetached")
					? clipboard.stream().map(q -> q.link(List.of())).toList() : clipboard;
				var next = QuestLayout.paste(book(), source, destination, cellX, cellY);
				history.edit(next);
				pasted = next.quests().stream().map(Quest::id).filter(id -> book().get(id) == null).toList();
				return;
			}
			QuestBook.require(!batch.isEmpty(), "selection");
			switch (action) {
				case "copy" -> {
					clipboard = selection();
					notice("batch.copied", MINT);
				}
				case "layout" -> history.edit(QuestLayout.arrange(book(), batch));
				case "delete" -> {
					var ids = Set.copyOf(batch);
					var next = QuestLayout.delete(book(), ids);
					confirm(t("batch.remove", ids.size()), t("remove.info"), () -> {
						try {
							history.edit(next);
						} catch (IllegalArgumentException e) {
							notice("error." + e.getMessage(), RED);
						}
					});
				}
			}
		} catch (IllegalArgumentException e) {
			notice("error." + e.getMessage(), RED);
		}
	}

	private void nudge(int dx, int dy) {
		try {
			history.edit(QuestLayout.move(book(), batch, dx, dy));
		} catch (IllegalArgumentException e) {
			notice("error." + e.getMessage(), RED);
		}
	}

	private void labels() {
		names = !names;
		fit();
		rebuildWidgets();
	}

	private void sheet(Quest q) {
		pane = Math.min(width - 26, 258);
		rail = (width - pane) / 2;
		sheetHeight = Math.min(height - 14, details.preferredHeight(q, pane, editing));
		sheetTop = (height - sheetHeight) / 2;
		String id = q.id();
		boolean pin = view().pin().equals(id);
		tool(rail + pane - 18, sheetTop + 1, Mark.CLOSE, t("fold"), 0xFFFF5555, false, this::fold);
		tool(rail + pane - 34, sheetTop + 1, Mark.PIN, t(pin ? "unpin" : "pin"),
			pin ? GOLD : QuestArt.ACCENT, false, () -> QuestClient.send("pin", pin ? "" : id, ""));
		if (editing) {
			int y = sheetTop + sheetHeight - 18;
			int step = (pane - 2) / 4;
			button(rail + 2, y, step - 2, "modify", () -> edit(book().get(id)));
			button(rail + step + 2, y, step - 2, "finish", () -> finish(q)).active = !done(q);
			button(rail + 2 * step + 2, y, step - 2, "copy", () -> draft(book().get(id)));
			button(rail + 3 * step + 2, y, step - 2, "delete", () -> remove(q));
		}
	}

	private void finish(Quest q) {
		var branch = book().unfinishedBranch(q.id(), QuestClient.done);
		if (branch.size() == 1) {
			QuestClient.send("finish", q.id(), "");
		} else if (!branch.isEmpty()) {
			var names = Component.empty();
			for (int i = 0; i < Math.min(3, branch.size() - 1); i++) {
				if (i > 0) {
					names.append(", ");
				}
				names.append(label(branch.get(i).title()));
			}
			if (branch.size() > 4) {
				names.append("...");
			}
			confirm(t("finish"), t("finish.branch", label(q.title()), branch.size() - 1, names),
				() -> QuestClient.send("finish", q.id(), "branch"));
		}
	}

	private void toggleEdit() {
		if (view().editor()) {
			editing = !editing;
			placed = false;
			filter = 0;
			fold();
		}
	}

	private void fold() {
		expanded = false;
		visited.clear();
		details.reset();
		rebuildWidgets();
	}

	@Override
	public void onClose() {
		if (expanded) {
			if (!details.dismiss()) {
				fold();
			}
		} else {
			super.onClose();
		}
	}

	@Override
	public void resize(Minecraft mc, int width, int height) {
		placed = false;
		expanded = false;
		visited.clear();
		details.reset();
		super.resize(mc, width, height);
	}

	@Override
	void update(String action, String message, boolean refresh) {
		super.update(action, message, refresh);
		if (action.equals("saved")) {
			acknowledge();
			if (pendingSection != null && book().chapter(pendingSection) != null) {
				chapter(pendingSection);
			}
			if (!pasted.isEmpty() && book().get(pasted.getFirst()) != null) {
				batch.clear();
				batch.addAll(pasted);
				selected = pasted.getFirst();
				placed = false;
			}
		} else if (action.equals("error")) {
			history.reject();
		}
		if (refresh || action.equals("error") || action.equals("saved")) {
			pasted = List.of();
			pendingSection = null;
		}
		if (refresh) {
			visited.clear();
			details.reset();
		}
		if (!refresh && editing && view().editor() && (!menu.isEmpty() || targetField != null)) {
			return;
		}
		if (refresh || action.equals("ok") || editing && !view().editor()
				|| moving == null && !panning && !marquee && linking == null) {
			rebuildWidgets();
		}
	}

	private void help() {
		details.help = !details.help;
	}

	private void choosePin() {
		var choices = new ArrayList<Choice>();
		for (var q : book().quests()) {
			choices.add(new Choice(label(q.title()).copy().append("  [").append(chapterName(q.chapter())).append("]"),
				q.id(), choices.size(), icon(q.icon())));
		}
		pick(right - 254, top + 6, 250, "pin.pick", choices, c -> QuestClient.send("pin", c.searchKey(), ""));
	}

	private void filters() {
		List<Choice> choices = new ArrayList<>();
		for (String key : FILTERS) {
			choices.add(new Choice(t(key), key, choices.size()));
		}
		pick(right - 200, top + 6, 200, "filter", choices, choice -> {
			filter = choice.index();
			batch.clear();
			rebuildWidgets();
		});
	}

	private boolean matches(Quest q) {
		return filter == 0 || status(q).equals(FILTERS[filter]);
	}

	private void search() {
		var list = book().quests();
		var choices = new ArrayList<Choice>();
		for (var q : list) {
			String key = q.id() + " " + q.icon() + " " + label(q.description()).getString() + " " + t(status(q)).getString();
			for (var goal : q.goals()) {
				key += " " + goal.target() + " " + target(goal).getString();
			}
			var label = label(q.title()).copy().append("  /  ").append(chapterName(q.chapter()));
			choices.add(new Choice(label, key, choices.size(), icon(q.icon())));
		}
		pick(right - 254, top + 6, 250, "find", choices, c -> jump(list.get(c.index()).id()));
	}

	private void chapter(String name) {
		var entry = book().quests().stream().filter(q -> q.chapter().equals(name)).findFirst();
		section = name;
		selected = entry.map(Quest::id).orElse("");
		if (expanded) {
			details.reset();
		}
		expanded = false;
		placed = false;
		rebuildWidgets();
	}

	void jump(String id) {
		Quest q = book().get(id);
		if (q == null) {
			return;
		}
		if (!matches(q)) {
			filter = 0;
		}
		if (expanded && !id.equals(selected)) {
			visited.add(selected);
			if (visited.size() > 64) {
				visited.removeFirst();
			}
		}
		selected = id;
		expanded = true;
		details.reset();
		rebuildWidgets();
		reveal(q);
	}

	void save(Quest quest) {
		history.edit(quest.id(), quest);
	}

	void acknowledge() {
		history.acknowledge();
	}

	void rejected() {
		history.reject();
	}

	private void travel(boolean forward) {
		try {
			history.travel(forward);
		} catch (IllegalArgumentException e) {
			notice("error." + e.getMessage(), RED);
		}
	}

	private void remove(Quest q) {
		confirm(t("remove", label(q.title())), t("remove.info"), () -> {
			try {
				history.edit(q.id(), null);
			} catch (IllegalArgumentException e) {
				notice("error." + e.getMessage(), RED);
			}
		});
	}

	private void edit(Quest q) {
		if (q != null && !history.busy()) {
			minecraft.setScreen(new QuestEditor(this, q));
		}
	}

	static Quest space(Quest candidate) {
		List<Quest> others = book().quests().stream().filter(q -> q.chapter().equals(candidate.chapter())
			&& !q.id().equals(candidate.id()) && q.x() == candidate.x()).toList();
		int y = candidate.y();
		for (int i = 0; i <= others.size(); i++) {
			int row = y;
			if (others.stream().noneMatch(q -> q.y() == row)) {
				break;
			}
			y = y >= 1000 ? -1000 : y + 1;
		}
		return candidate.move(candidate.x(), y);
	}

	private void draft(Quest from) {
		Quest near = book().get(selected);
		int x = near == null ? 0 : Math.min(1000, near.x() + 1);
		int y = near == null ? 0 : near.y();
		if (from == null) {
			createMenu(right - 140, bottom - 95, x, y, List.of());
			return;
		}
		String id = UUID.randomUUID().toString();
		edit(space(new Quest(id, section, from.title(), from.description(), from.icon(), x, y, from.requires(),
			from.goals(), from.rewards(), from.frame())));
	}

	private record Option(Component label, Runnable action) {}

	private final List<Option> menu = new ArrayList<>();
	private int menuX, menuY, menuWidth, cursor;
	private Component menuTitle;
	private String pendingSection;

	boolean editing() {
		return editing;
	}

	void saveChapters(QuestBook next, String focus) {
		history.edit(next);
		pendingSection = focus;
	}

	private void newChapter() {
		if (!history.busy()) {
			minecraft.setScreen(new ChapterEditor(this, null));
		}
	}

	private void chapterMenu(int x, int y, Chapter entry) {
		menuAt(x, y);
		option("chapter.add", this::newChapter);
		if (entry == null) {
			return;
		}
		option("chapter.edit", () -> minecraft.setScreen(new ChapterEditor(this, entry)));
		var entries = new ArrayList<>(book().chapters());
		int index = entries.indexOf(entry);
		if (index > 0) {
			option("chapter.up", () -> reorder(entries, index, -1));
		}
		if (index + 1 < entries.size()) {
			option("chapter.down", () -> reorder(entries, index, 1));
		}
		option("delete", () -> {
			var keep = book().quests().stream().filter(q -> !q.chapter().equals(entry.id())).toList();
			int count = book().quests().size() - keep.size();
			confirm(t("remove", label(entry.title())), t("chapter.remove", count), () -> {
				try {
					entries.remove(entry);
					history.edit(book().withQuests(keep).withChapters(entries));
				} catch (IllegalArgumentException e) {
					notice("error." + e.getMessage(), RED);
				}
			});
		});
	}

	private void reorder(List<Chapter> entries, int index, int delta) {
		Collections.swap(entries, index, index + delta);
		history.edit(book().withChapters(entries));
	}

	private void moveToChapter(Quest quest, int x, int y) {
		var choices = new ArrayList<Choice>();
		for (var entry : book().chapters()) {
			if (!entry.id().equals(quest.chapter())) {
				choices.add(new Choice(label(entry.title()), entry.id(), choices.size(), icon(entry.icon())));
			}
		}
		String revision = QuestClient.revision;
		pick(x, y - 18, 200, "chapters", choices, choice -> {
			try {
				QuestBook.require(revision.equals(QuestClient.revision) && view().editor(), "stale");
				save(space(new Quest(quest.id(), choice.searchKey(), quest.title(), quest.description(), quest.icon(),
					quest.x(), quest.y(), quest.requires(), quest.goals(), quest.rewards(), quest.frame())));
				pendingSection = choice.searchKey();
			} catch (IllegalArgumentException e) {
				notice("error." + e.getMessage(), RED);
			}
		});
	}

	private void dependencies(Set<String> children, Set<String> parents, boolean add) {
		try {
			history.edit(QuestLayout.dependencies(book(), children, parents, add));
		} catch (IllegalArgumentException e) {
			notice("error." + e.getMessage(), RED);
		}
	}

	private void pickUp(Quest q) {
		batch.add(q.id());
		dragOriginX = dragX = x(q);
		dragOriginY = dragY = y(q);
		moving = q.id();
		carrying = true;
	}

	private void questMenu(Quest q, int mx, int my) {
		menuAt(mx, my, label(q.title()));
		if (!batch.isEmpty() && !batch.contains(q.id())) {
			var target = Set.of(q.id());
			var group = new LinkedHashSet<>(batch);
			option("links.addParents", () -> dependencies(target, group, true));
			option("links.removeParents", () -> dependencies(target, group, false));
			option("links.addChildren", () -> dependencies(group, target, true));
			option("links.removeChildren", () -> dependencies(group, target, false));
			return;
		}
		if (batch.contains(q.id())) {
			option("batch.move", () -> pickUp(q));
			option("batch.copy", () -> command("copy"));
			option("batch.layout", () -> command("layout"));
			option("batch.delete", () -> command("delete"));
		} else {
			option("modify", () -> edit(q));
			if (!done(q)) {
				option("finish", () -> finish(q));
			}
			option("slot.move", () -> pickUp(q));
			option("chapter", () -> moveToChapter(q, mx, my));
			option("copy", () -> {
				clipboard = List.of(q);
				notice("batch.copied", MINT);
			});
			option("delete", () -> remove(q));
		}
	}

	private void createMenu(int mx, int my, int x, int y, List<String> links) {
		menuAt(mx, my);
		if (section.isEmpty()) {
			option("chapter.add", this::newChapter);
			return;
		}
		if (!clipboard.isEmpty() && links.isEmpty()) {
			option("batch.paste", () -> command("paste", x, y));
			if (clipboard.stream().anyMatch(q -> !q.requires().isEmpty())) {
				option("batch.pasteDetached", () -> command("pasteDetached", x, y));
			}
		}
		String revision = QuestClient.revision;
		String destination = section;
		for (Kind type : Kind.values()) {
			option(kind(type), () -> {
				if (type == Kind.CHECK) {
					quickQuest(revision, destination, x, y, links, type, "");
				} else if (type == Kind.SIGNAL || type == Kind.ADVANCEMENT) {
					var box = input(Math.clamp(mx, 2, width - 202), Math.clamp(my, 2, height - 22),
						200, "target", "", 128, value -> {});
					setFocused(box);
					targetField = box;
					submitTarget = () -> quickQuest(revision, destination, x, y, links, type, box.getValue().strip());
				} else {
					targets(mx, my - 18, 210, type, key -> quickQuest(revision, destination, x, y, links, type, key));
				}
			});
		}
	}

	private void quickQuest(String revision, String destination, int x, int y, List<String> links, Kind type, String key) {
		try {
			QuestBook.require(revision.equals(QuestClient.revision) && view().editor(), "stale");
			var goal = new Goal(type, key, 1);
			String item = (type.item() || type == Kind.BREAK) && !icon(key).isEmpty() ? key : "minecraft:book";
			String name = key.isEmpty() ? "@" + kind(type) : target(goal).getString();
			if (name.length() > 64) {
				name = "@" + kind(type);
			}
			var q = space(new Quest(UUID.randomUUID().toString(), destination, name, "", item, x, y,
				links, List.of(goal), List.of(), Frame.AUTO));
			save(q);
		} catch (IllegalArgumentException e) {
			notice("error." + e.getMessage(), RED);
		}
	}

	private EditBox targetField;
	private Runnable submitTarget;

	void slotMenu(Quest quest, boolean goal, int index, int x, int y) {
		if (editing && expanded && !history.busy() && view().editor()) {
			new QuestSlotMenu(this, quest, goal, index, x, y).open();
		}
	}

	void slotInput(int x, int y, String hint, String initial, Consumer<String> submit) {
		int w = Math.min(width - 8, 180);
		var box = input(Math.clamp(x, 3, width - w - 3), Math.clamp(y, 3, height - 22), w,
			hint, initial, 128, value -> {});
		// Keep input events on the screen, but render above the modal quest sheet.
		removeWidget(box);
		addWidget(box);
		targetField = box;
		setFocused(box);
		box.setHighlightPos(0);
		submitTarget = () -> submit.accept(box.getValue().strip());
	}

	void menuAt(int x, int y) {
		menuAt(x, y, null);
	}

	void menuAt(int x, int y, Component title) {
		menu.clear();
		menuTitle = title;
		menuX = x;
		menuY = y;
		cursor = -1;
		menuWidth = title == null ? 110 : Math.clamp(font.width(title) + 18, 110, 210);
	}

	void option(String key, Runnable action) {
		var text = t(key);
		menu.add(new Option(text, action));
		menuWidth = Math.min(width - 4, Math.max(menuWidth, font.width(text) + 18));
		menuX = Math.clamp(menuX, 2, width - menuWidth - 2);
		menuY = Math.clamp(menuY, menuTitle == null ? 2 : 20, height - menu.size() * 18 - 2);
	}

	private int optionAt(double x, double y) {
		return x >= menuX && x < menuX + menuWidth && y >= menuY && y < menuY + 18 * menu.size()
			? (int) (y - menuY) / 18 : -1;
	}

	private void choose(int row) {
		var option = row < 0 ? null : menu.get(row);
		menu.clear();
		if (option != null) {
			try {
				option.action.run();
			} catch (IllegalArgumentException e) {
				notice("error." + e.getMessage(), RED);
			}
		}
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partial) {
		if (carrying && book().get(moving) != null) {
			var anchor = book().get(moving);
			dragX = dragOriginX + (gx(mx) - anchor.x()) * pitch();
			dragY = dragOriginY + (gy(my) - anchor.y()) * rise();
		}
		super.render(g, mx, my, partial);
		if (expanded && targetField != null) {
			g.pose().pushPose();
			g.pose().translate(0, 0, 450);
			targetField.render(g, mx, my, partial);
			g.pose().popPose();
		}
		if (!menu.isEmpty()) {
			g.pose().pushPose();
			g.pose().translate(0, 0, 400);
			int header = menuTitle == null ? 0 : 18;
			QuestArt.panel(g, menuX - 1, menuY - 1 - header, menuWidth + 2, menu.size() * 18 + 2 + header);
			if (menuTitle != null) {
				line(g, menuTitle, menuX + 7, menuY - 13, menuWidth - 12, GOLD);
				g.fill(menuX + 3, menuY - 1, menuX + menuWidth - 3, menuY, QuestArt.BORDER);
			}
			int hover = cursor < 0 ? optionAt(mx, my) : cursor;
			for (int i = 0; i < menu.size(); i++) {
				int y = menuY + i * 18;
				if (i == hover) {
					g.fill(menuX, y, menuX + menuWidth, y + 18, 0x60999999);
				}
				line(g, menu.get(i).label, menuX + 7, y + 5, menuWidth - 12, i == hover ? GOLD : TEXT);
			}
			g.pose().popPose();
		}
	}

	private int pitch() {
		int factor = names ? 76 : 56;
		return Math.max(23, SCALES[zoom] * factor / 100);
	}

	private int rise() {
		return Math.max(names ? 2 * radius() + captionHeight() + 7 : 23, SCALES[zoom] * 56 / 100);
	}

	private int radius() {
		return Math.clamp(SCALES[zoom] * 14 / 100, 8, 30);
	}

	private int radius(Quest q) {
		return switch (q.frame()) {
			case DIAMOND -> Math.round(radius() * 1.28F);
			case CIRCLE -> Math.round(radius() * .9F);
			default -> radius();
		};
	}

	private int x(Quest q) {
		int offset = moving != null && batch.contains(q.id()) ? dragX - dragOriginX : 0;
		return mapX + (int) Math.round(originX + q.x() * pitch()) + offset;
	}

	private int y(Quest q) {
		int offset = moving != null && batch.contains(q.id()) ? dragY - dragOriginY : 0;
		return mapY + (int) Math.round(originY + q.y() * rise()) + offset;
	}

	/** Center a search result only when it lies beyond the viewport. */
	private void reveal(Quest q) {
		int edge = radius(q) + 4;
		int padding = Math.max(edge, names ? Math.min(pitch() / 2, 26) : 0);
		if (x(q) < mapX + padding || x(q) > mapX + mapW - padding) {
			originX = mapW * .5 - q.x() * pitch();
		}
		if (y(q) < mapY + edge || y(q) > bottom - FOOTER - edge - captionHeight()) {
			originY = centerY() - q.y() * rise();
		}
	}

	private int captionHeight() {
		return !names ? 0 : pitch() < 72 ? 20 : 14;
	}

	private double centerY() {
		return (mapH - FOOTER - captionHeight()) * .5;
	}

	private void reset() {
		expanded = false;
		visited.clear();
		details.reset();
		fit();
		rebuildWidgets();
	}

	private int mapPadding() {
		return Math.max(names ? Math.min(pitch() + 2, 54) : 0, 2 * Math.round(radius() * 1.28F) + 8);
	}

	private void fit() {
		var xs = chapter.stream().mapToInt(Quest::x).summaryStatistics();
		var ys = chapter.stream().mapToInt(Quest::y).summaryStatistics();
		placed = true;
		zoom = NORMAL;
		if (chapter.isEmpty()) {
			originX = mapW / 2D;
			originY = centerY();
			return;
		}
		while (zoom > 0 && ((xs.getMax() - xs.getMin()) * pitch() > mapW - mapPadding()
				|| (ys.getMax() - ys.getMin()) * rise() + 2 * radius() + 14 + captionHeight() > mapH - FOOTER)) {
			zoom--;
		}
		originX = (mapW - (xs.getMin() + xs.getMax()) * pitch()) / 2D;
		originY = centerY() - (ys.getMin() + ys.getMax()) * rise() / 2D;
	}

	private void scale(int step, double mx, double my) {
		double x = (mx - originX) / pitch(), y = (my - originY) / rise();
		zoom = Math.clamp(zoom + step, 0, SCALES.length - 1);
		originX = mx - x * pitch();
		originY = my - y * rise();
		rebuildWidgets();
	}

	private boolean map(double x, double y) {
		return !contents.covers(x) && x >= mapX && x < mapX + mapW && y >= mapY && y < bottom - FOOTER;
	}

	private Quest at(double mx, double my) {
		if (map(mx, my)) {
			for (Quest q : chapter) {
				if (matches(q) && QuestArt.contains(q.frame(), radius(q), mx - x(q), my - y(q))) {
					return q;
				}
			}
		}
		return null;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (!menu.isEmpty() || targetField != null) {
			return true;
		}
		if (moving != null || marquee || linking != null) {
			return true;
		}
		if (details.help) {
			return true;
		}
		if (expanded) {
			details.scroll(dy);
		} else if (contents.covers(mx)) {
			contents.scroll(dy > 0 ? -1 : 1);
		} else if (map(mx, my)) {
			double delta = dy == 0 ? dx : dy;
			if (delta == 0) {
				return true;
			}
			// FTB-style navigation: the wheel zooms at the pointer, Shift + wheel pans sideways.
			if (hasShiftDown()) {
				originX += delta * 15;
			} else {
				scale(delta > 0 ? 1 : -1, mx - mapX, my - mapY);
			}
		}
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (targetField != null) {
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
				if (key != GLFW.GLFW_KEY_ESCAPE) {
					submitTarget.run();
				}
				rebuildWidgets();
				return true;
			}
			return super.keyPressed(key, scan, mods);
		}
		if (!menu.isEmpty()) {
			switch (key) {
				case GLFW.GLFW_KEY_UP -> cursor = cursor <= 0 ? menu.size() - 1 : cursor - 1;
				case GLFW.GLFW_KEY_DOWN -> cursor = (cursor + 1) % menu.size();
				case GLFW.GLFW_KEY_ENTER -> choose(Math.max(0, cursor));
				case GLFW.GLFW_KEY_ESCAPE -> menu.clear();
			}
			return true;
		}
		if (details.help) {
			details.help = false;
			return true;
		}
		if (editing && (moving != null || marquee || linking != null)) {
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				marquee = false;
				moving = null;
				carrying = false;
				linking = null;
			}
			return true;
		}
		if (editing && !expanded) {
			if (hasControlDown()) {
				String action = switch (key) {
					case GLFW.GLFW_KEY_A -> "all";
					case GLFW.GLFW_KEY_C -> "copy";
					case GLFW.GLFW_KEY_V -> "paste";
					case GLFW.GLFW_KEY_L -> "layout";
					default -> "";
				};
				if (!action.isEmpty()) {
					command(action);
					return true;
				}
			}
			if (!batch.isEmpty()) {
				switch (key) {
					case GLFW.GLFW_KEY_ESCAPE -> batch.clear();
					case GLFW.GLFW_KEY_DELETE -> command("delete");
					case GLFW.GLFW_KEY_LEFT -> nudge(-1, 0);
					case GLFW.GLFW_KEY_RIGHT -> nudge(1, 0);
					case GLFW.GLFW_KEY_UP -> nudge(0, -1);
					case GLFW.GLFW_KEY_DOWN -> nudge(0, 1);
					default -> {
						if (hasControlDown() && key == GLFW.GLFW_KEY_D) {
							command("copy");
							command("paste");
							return true;
						}
						return mapKey(key, scan, mods);
					}
				}
				return true;
			}
		}
		return mapKey(key, scan, mods);
	}

	private boolean mapKey(int key, int scan, int mods) {
		if (expanded && key == GLFW.GLFW_KEY_BACKSPACE) {
			if (!details.dismiss()) {
				if (visited.isEmpty()) {
					fold();
				} else {
					expanded = false;
					jump(visited.removeLast());
				}
			}
			return true;
		}
		if (!expanded && (key == GLFW.GLFW_KEY_EQUAL || key == GLFW.GLFW_KEY_MINUS)) {
			scale(key == GLFW.GLFW_KEY_EQUAL ? 1 : -1, mapW * .5, centerY());
			return true;
		}
		if (hasControlDown()) {
			if (key == GLFW.GLFW_KEY_F) {
				search();
				return true;
			}
			if (key == GLFW.GLFW_KEY_E) {
				toggleEdit();
				return true;
			}
			if (editing && (key == GLFW.GLFW_KEY_Z || key == GLFW.GLFW_KEY_Y)) {
				travel(key == GLFW.GLFW_KEY_Y || hasShiftDown());
				return true;
			}
			if (editing && key == GLFW.GLFW_KEY_D && book().get(selected) != null) {
				draft(book().get(selected));
				return true;
			}
		}
		if (key == GLFW.GLFW_KEY_HOME) {
			reset();
			return true;
		}
		if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
			visited.clear();
			chapter(contents.neighbour(key == GLFW.GLFW_KEY_PAGE_UP ? -1 : 1));
			return true;
		}
		if (editing && expanded && key == GLFW.GLFW_KEY_DELETE && book().get(selected) != null) {
			remove(book().get(selected));
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (carrying) {
			var anchor = book().get(moving);
			moving = null;
			carrying = false;
			if (button != 1 && map(mx, my) && anchor != null) {
				int dx = gx(mx) - anchor.x();
				int dy = gy(my) - anchor.y();
				if (dx != 0 || dy != 0) {
					nudge(dx, dy);
				}
			}
			return true;
		}
		if (targetField != null) {
			if (!targetField.isMouseOver(mx, my)) {
				rebuildWidgets();
				return true;
			}
			return super.mouseClicked(mx, my, button);
		}
		if (!menu.isEmpty()) {
			choose(button == 0 ? optionAt(mx, my) : -1);
			return true;
		}
		if (details.help) {
			details.help = false;
			return true;
		}
		if (expanded && details.clickMenu(mx, my, button)) {
			return true;
		}
		if (super.mouseClicked(mx, my, button)) {
			return true;
		}
		if (expanded) {
			if (mx < rail || mx >= rail + pane || my < sheetTop || my >= sheetTop + sheetHeight) {
				fold();
			} else if (button == 0 || editing && button == 1) {
				details.click(mx, my, button);
			}
			return true;
		}
		if (button == 0 && contents.toggle(mx, my)) {
			placed = false;
			rebuildWidgets();
			return true;
		}
		if (contents.add(mx, my)) {
			newChapter();
			return true;
		}
		String choice = contents.at(mx, my);
		if (editing && button == 1 && contents.covers(mx)) {
			chapterMenu((int) mx, (int) my, choice == null ? null : book().chapter(choice));
			return true;
		}
		if (choice != null && button == 0) {
			chapter(choice);
			return true;
		}
		if (!map(mx, my)) {
			return false;
		}
		Quest q = at(mx, my);
		if (editing && button == 0 && hasControlDown()) {
			if (q != null) {
				if (!batch.remove(q.id())) {
					batch.add(q.id());
				}
			} else {
				marquee = true;
				startX = (int) mx;
				startY = (int) my;
			}
		} else if (editing && button == 1) {
			if (q == null) {
				if (atCell(mx, my) == null) {
					createMenu((int) mx, (int) my, gx(mx), gy(my), List.of());
				} else {
					notice("error.occupied", RED);
				}
			} else {
				questMenu(q, (int) mx, (int) my);
			}
		} else if (editing && button == 2 && q != null) {
			pickUp(q);
		} else if (button == 1 && q != null) {
			QuestClient.send("pin", view().pin().equals(q.id()) ? "" : q.id(), "");
		} else if (button == 0 && q != null) {
			if (!editing) {
				jump(q.id());
			} else if (hasAltDown()) {
				if (GLFW.glfwGetKey(minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_RIGHT_ALT) == GLFW.GLFW_PRESS) {
					clipboard = List.of(q);
					minecraft.keyboardHandler.setClipboard(q.id());
					notice("batch.idCopied", MINT);
				} else {
					edit(q);
				}
			} else if (hasShiftDown()) {
				linking = q.id();
			} else {
				if (!batch.contains(q.id())) {
					batch.clear();
					batch.add(q.id());
				}
				dragX = x(q);
				dragY = y(q);
				dragOriginX = dragX;
				dragOriginY = dragY;
				grabX = mx - dragX;
				grabY = my - dragY;
				moving = q.id();
			}
		} else {
			if (button == 0 && editing) {
				batch.clear();
			}
			panning = true;
		}
		return true;
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		if (marquee) {
			return true;
		}
		if (moving != null) {
			dragX = (int) Math.round(mx - grabX);
			dragY = (int) Math.round(my - grabY);
			return true;
		}
		if (panning) {
			originX += dx;
			originY += dy;
			return true;
		}
		return linking != null || super.mouseDragged(mx, my, button, dx, dy);
	}

	private int gx(double mx) {
		return Math.clamp(Math.round((mx - mapX - originX) / pitch()), -1000, 1000);
	}

	private Quest atCell(double mx, double my) {
		int x = gx(mx), y = gy(my);
		return chapter.stream().filter(q -> q.x() == x && q.y() == y).findFirst().orElse(null);
	}

	private int gy(double my) {
		return Math.clamp(Math.round((my - mapY - originY) / rise()), -1000, 1000);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		panning = false;
		if (carrying) {
			return true;
		}
		if (marquee) {
			marquee = false;
			chapter.stream().filter(this::matches).filter(q -> enclosed(q, mx, my)).map(Quest::id).forEach(batch::add);
			return true;
		}
		try {
			if (moving != null) {
				var q = book().get(moving);
				moving = null;
				if (map(mx, my) && q != null) {
					int x = gx(dragX), y = gy(dragY);
					if (x != q.x() || y != q.y()) {
						nudge(x - q.x(), y - q.y());
					} else if (batch.size() == 1) {
						batch.clear();
						jump(q.id());
					}
				}
				return true;
			}
			if (linking != null) {
				String id = linking;
				linking = null;
				Quest target = at(mx, my);
				if (target == null && map(mx, my)) {
					var parents = batch.contains(id) ? List.copyOf(batch) : List.of(id);
					QuestBook.require(parents.size() <= QuestBook.MAX_LINKS, "size");
					createMenu((int) mx, (int) my, gx(mx), gy(my), parents);
				} else if (target != null && !target.id().equals(id)) {
					var parents = new ArrayList<>(target.requires());
					var sources = batch.contains(id) ? new LinkedHashSet<>(batch) : new LinkedHashSet<>(List.of(id));
					sources.remove(target.id());
					if (parents.containsAll(sources)) {
						parents.removeAll(sources);
					} else {
						sources.removeAll(parents);
						parents.addAll(sources);
					}
					save(target.link(parents));
				}
				return true;
			}
		} catch (IllegalArgumentException e) {
			notice("error." + e.getMessage(), RED);
			return true;
		}
		return super.mouseReleased(mx, my, button);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		var background = OrbitalGeometry.widget(g, 0);
		QuestArt.draftingTable(background, width, height, mapX + (int) originX, mapY + (int) originY);
		background.finish();
		paint(g, mx, my);
	}

	@Override
	void paint(GuiGraphics g, int mx, int my) {
		if (menu.isEmpty() && moving == null && linking == null && !panning && !marquee) {
			contents.track(expanded || details.help ? -1 : mx, my);
		}
		Quest hover = expanded || details.help || marquee || !menu.isEmpty() ? null : at(mx, my);
		if (editing && !expanded) {
			for (Button tool : batchTools) {
				tool.visible = !contents.covers(tool.getX());
			}
			if (shownCount != batch.size()) {
				shownCount = batch.size();
				batchTools.getFirst().setMessage(t("batch.all").copy().append(" " + shownCount));
			}
		}
		g.enableScissor(contents.visibleWidth(), mapY, mapX + mapW, bottom - FOOTER);
		var geo = OrbitalGeometry.widget(g, 0);
		if (editing) {
			int x0 = mapX + Math.floorMod((int) originX, pitch());
			int y0 = mapY + Math.floorMod((int) originY, rise());
			for (int x = x0; x < right; x += pitch()) {
				geo.rect(x, mapY, 1, mapH, 0x20FFFFFF);
			}
			for (int y = y0; y < bottom - FOOTER; y += rise()) {
				geo.rect(mapX, y, mapW, 1, 0x20FFFFFF);
			}
		}
		for (Quest q : chapter) {
			for (String id : q.requires()) {
				var from = book().get(id);
				if (from != null && section.equals(from.chapter()) && inRange(from, q)) {
					boolean focus = q == hover || from == hover || batch.contains(q.id()) || batch.contains(id);
					int ink = focus ? QuestArt.LINE_FOCUS : !matches(q) ? QuestArt.LINE_LOCKED
						: done(q) && done(from) ? QuestArt.LINE_DONE : done(from) ? QuestArt.LINE_OPEN
						: QuestArt.LINE_LOCKED;
					QuestArt.route(geo, x(from), y(from), x(q), y(q), ink, radius(from), radius(q), focus);
				}
			}
		}
		if (linking != null && book().get(linking) != null) {
			var q = book().get(linking);
			QuestArt.route(geo, x(q), y(q), mx, my, GOLD, radius(q), 0, true);
		}
		for (Quest q : chapter) {
			if (onscreen(q)) {
				if (editing && (batch.contains(q.id()) || marquee && enclosed(q, mx, my))) {
					QuestArt.selection(geo, q.frame(), x(q), y(q), radius(q) + 3, GOLD);
				}
				QuestArt.node(geo, q, x(q), y(q), radius(q), q == hover || q.id().equals(moving), !matches(q));
			}
		}
		if (marquee) {
			geo.rounded(Math.min(startX, mx), Math.min(startY, my), Math.abs(mx - startX), Math.abs(my - startY),
				3, 1, BLUE, 0x273BDDFF, 0x1345D8FF);
		}
		geo.finish();
		for (Quest q : chapter) {
			if (onscreen(q)) {
				paintItem(g, q, hover == q);
			}
		}
		if (chapter.isEmpty()) {
			var hint = editing ? t(section.isEmpty() ? "chapter.start" : "chapter.create") : t("empty");
			g.drawCenteredString(font, trim(hint, mapW - 8), mapX + mapW / 2, mapY + (mapH - FOOTER) / 2, TEXT);
		}
		g.disableScissor();
		contents.paint(g, expanded || details.help ? -1 : mx, my);
		QuestArt.rail(g, right - QuestRail.EDGE, 0, QuestRail.EDGE, bottom);
		if (editing) {
			g.fill(right - 15, bottom - 24, right - 5, bottom - 23, GOLD);
		}
		if (expanded) {
			g.pose().pushPose();
			g.pose().translate(0, 0, 210);
			g.fill(0, 0, width, height, 0x960A0D14);
			details.paint(g, book().get(selected), rail, sheetTop, pane, sheetHeight,
				menu.isEmpty() && targetField == null ? mx : -1, my, editing);
			g.pose().popPose();
		} else {
			if (details.help) {
				details.showKeys(g, width, height, editing);
			}
			if (hover != null && moving == null && linking == null && !panning) {
				card(g, hover, mx, my);
			}
		}
	}

	private boolean enclosed(Quest q, double mx, double my) {
		return x(q) >= Math.min(startX, mx) && x(q) <= Math.max(startX, mx)
			&& y(q) >= Math.min(startY, my) && y(q) <= Math.max(startY, my);
	}

	private boolean inRange(Quest a, Quest b) {
		return Math.max(x(a), x(b)) >= mapX && Math.min(x(a), x(b)) <= mapX + mapW
			&& Math.max(y(a), y(b)) >= mapY && Math.min(y(a), y(b)) <= bottom - FOOTER;
	}

	private boolean onscreen(Quest q) {
		int padding = radius(q) + 8;
		return x(q) >= mapX - padding && x(q) <= mapX + mapW + padding
			&& y(q) >= mapY - padding && y(q) <= bottom - FOOTER + padding;
	}

	private void paintItem(GuiGraphics g, Quest q, boolean hover) {
		int x = x(q), y = y(q);
		int offset = Math.round(radius() * 2F / 3F);
		g.pose().pushPose();
		g.pose().translate(x - offset, y - offset, 0);
		float size = offset / 8F;
		g.pose().scale(size, size, 1);
		g.renderItem(icon(q.icon()), 0, 0);
		g.pose().popPose();
		g.pose().pushPose();
		g.pose().translate(0, 0, 180);
		boolean dim = !matches(q);
		if (dim || hover || !open(q)) {
			var overlay = OrbitalGeometry.widget(g, 0);
			QuestArt.overlay(overlay, q, x, y, radius(q), dim, hover);
			overlay.finish();
		}
		if (!dim) {
			QuestArt.badge(g, q, x, y, radius(q));
		}
		g.pose().popPose();
		int room = 2 * Math.min(x - mapX, mapX + mapW - x) - 8;
		if (names && matches(q) && room >= 24 && y + radius(q) + captionHeight() <= bottom - FOOTER) {
			caption(g, q, x, y + radius(q) + 4, Math.min(room, pitch() - 4), hover ? GOLD : color(q));
		}
	}

	private void caption(GuiGraphics g, Quest q, int x, int y, int room, int ink) {
		var title = label(q.title());
		float scale = font.width(title) > room ? .8F : 1F;
		int width = (int) (room / scale);
		String text = title.getString();
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(scale, scale, 1);
		if (pitch() < 72 && font.width(text) > width) {
			String first = font.plainSubstrByWidth(text, width);
			drawCaption(g, first, ink);
			g.pose().translate(0, 10, 0);
			text = text.substring(first.length()).stripLeading();
		}
		drawCaption(g, trim(Component.literal(text), width), ink);
		g.pose().popPose();
	}

	private void drawCaption(GuiGraphics g, String text, int ink) {
		int x = -font.width(text) / 2;
		var plate = OrbitalGeometry.widget(g, 0);
		plate.rounded(x - 2, -1, font.width(text) + 4, 10, 3, 1, QuestArt.BORDER,
			0xE8222526, 0xF0131516);
		plate.finish();
		g.drawString(font, text, x, 0, ink);
	}

	private void card(GuiGraphics g, Quest q, int mx, int my) {
		if (!hasShiftDown() && !editing) {
			var title = label(q.title());
			int w = Math.min(font.width(title) + 10, width - 10);
			int x = Math.clamp(mx + 14 + w <= width - 3 ? mx + 14 : mx - w - 12, 3, width - w - 3);
			int y = Math.clamp(my - 13, 2, height - 19);
			var geo = OrbitalGeometry.widget(g, 390);
			geo.rounded(x, y, w, 16, 2, 1, QuestArt.BORDER, 0xFF222526, 0xFF121415);
			geo.finish();
			g.pose().pushPose();
			g.pose().translate(0, 0, 395);
			g.drawString(font, trim(title, w - 8), x + 5, y + 4, done(q) ? QuestArt.CHECK : QuestArt.ACCENT);
			g.pose().popPose();
			return;
		}
		List<Component> lines = new ArrayList<>();
		lines.add(label(q.title()).copy().withColor(color(q) & 0xFFFFFF));
		lines.add(t(status(q)));
		if (open(q)) {
			for (Goal goal : q.goals()) {
				String n = goal.value(q.id(), view().progress()) + "/" + goal.count();
				Component target = goal.target().isEmpty() ? t("check") : target(goal);
				lines.add(Component.literal(n + "   " + trim(target, 149)));
			}
		} else {
			for (String id : q.requires()) {
				Quest parent = book().get(id);
				if (parent != null && !done(parent)) {
					lines.add(t("needs", label(parent.title())));
				}
			}
		}
		lines.add(t(editing ? "edit.hint" : "track.hint").copy().withColor(DIM & 0xFFFFFF));
		g.renderComponentTooltip(font, lines, mx, my);
	}
}
