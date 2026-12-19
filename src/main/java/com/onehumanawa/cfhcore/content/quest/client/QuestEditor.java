package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.quest.QuestBook;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Frame;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Goal;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Kind;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Reward;
import com.onehumanawa.cfhcore.content.quest.client.QuestDropdown.Choice;

/** One detached draft survives field changes, paging, pickers and resizing. It never mutates the live book. */
final class QuestEditor extends QuestPage {
	private static final String[] TABS = {"info", "goals", "rewards", "links"};
	private final Quest source;
	private final String revision = QuestClient.revision;
	private final List<Goal> goals;
	private final List<Reward> rewards;
	private final List<String> links;
	private final boolean creating;
	private String id, name, chapter, icon, description;
	private Frame frame;
	private int xp, tab, index, x, y, w;
	private boolean waiting;
	private long sent;

	QuestEditor(QuestScreen parent, Quest quest) {
		super(parent, "editing");
		source = quest;
		id = quest.id();
		creating = QuestClient.book.get(id) == null;
		name = quest.title();
		chapter = quest.chapter();
		icon = quest.icon();
		description = quest.description();
		xp = quest.xp();
		frame = quest.frame();
		goals = new ArrayList<>(quest.goals());
		rewards = new ArrayList<>(quest.rewards());
		links = new ArrayList<>(quest.requires());
	}

	private Quest draft() {
		return new Quest(id, chapter.strip(), name.strip(), description, icon.strip(), source.x(), source.y(),
			links, goals, rewards, xp, frame);
	}

	@Override
	public DSPButton.Skin cfhcore$skin(AbstractWidget widget) {
		if (widget.getY() == top + 35) {
			return widget.getX() == x + tab * ((w + 3) / TABS.length) ? DSPButton.Skin.SELECTED_TAB : DSPButton.Skin.TAB;
		}
		return super.cfhcore$skin(widget);
	}

	@Override
	protected void init() {
		bounds(440, 292);
		x = left + 10;
		y = top + 61;
		w = span - 20;
		button(right - 118, top + 6, 52, "cancel", this::onClose);
		button(right - 62, top + 6, 54, "save", this::save).active = !waiting;
		int step = (w + 3) / TABS.length;
		for (int i = 0; i < TABS.length; i++) {
			int which = i;
			button(x + i * step, top + 35, step - 3, TABS[i], () -> {
				tab = which;
				show(0);
			}).active = i != tab;
		}
		switch (tab) {
			case 0 -> info();
			case 1 -> goal();
			case 2 -> reward();
			case 3 -> links();
			default -> throw new IllegalStateException();
		}
		if (waiting) {
			for (var child : children()) {
				if (child instanceof AbstractWidget widget) {
					widget.active = false;
				}
			}
		}
	}

	private void show(int next) {
		index = Math.max(0, next);
		rebuildWidgets();
	}

	private static String field(String value) {
		return label(value).getString();
	}

	private void info() {
		int half = w / 2;
		input(x, y + 12, half - 4, "name", field(name), 64, value -> name = value);
		button(x + half, y + 12, half, chapterName(chapter).copy().append("  v"), () -> {
			List<Choice> chapters = new ArrayList<>();
			for (var section : QuestClient.book.chapters()) {
				chapters.add(new Choice(label(section.title()), section.id(), chapters.size()));
			}
			pick(x + half, y + 12, half, "chapters", chapters, choice -> {
				chapter = choice.searchKey();
				rebuildWidgets();
			});
		});
		input(x + 21, y + 45, w - 156, "icon", icon, 128, value -> icon = value);
		button(x + w - 131, y + 45, 56, "choose", () -> items(x, y + 45, value -> {
			useIcon(value);
			rebuildWidgets();
		}));
		button(x + w - 71, y + 45, 71, "frame." + frame.name().toLowerCase(Locale.ROOT), () -> {
			frame = Frame.values()[(frame.ordinal() + 1) % Frame.values().length];
			rebuildWidgets();
		});
		var area = addRenderableWidget(new MultiLineEditBox(font, x, y + 78, w, Math.max(28, bottom - y - 103), t("description"), t("description")));
		area.setCharacterLimit(640);
		area.setValue(field(description));
		area.setValueListener(value -> description = value);
	}

	private void useIcon(String value) {
		icon = value;
		if (name.isBlank()) {
			String item = icon(value).getHoverName().getString();
			name = item.substring(0, Math.min(64, item.length()));
		}
	}

	/** A product is an inventory objective. Create processes do not fire the vanilla crafting event. */
	private void products() {
		if (minecraft.level == null) {
			return;
		}
		var products = new ArrayList<Choice>();
		for (var option : QuestRecipeCatalog.recipes(minecraft.level)) {
			var stack = option.icon();
			if (!stack.isEmpty()) {
				var product = stack.getHoverName().copy().append(" x" + stack.getCount() + " / ").append(option.label());
				products.add(new Choice(product, option.searchKey(), products.size(), stack));
			}
		}
		pick(x, y + 90, w, "batch.product", products, choice -> {
			var stack = choice.icon();
			String value = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
			goals.set(index, new Goal(Kind.HAVE, value, stack.getCount()));
			if (creating && name.isBlank()) {
				useIcon(value);
			}
			rebuildWidgets();
		});
	}

	private void pager(int size, int max, Runnable add, Runnable remove) {
		button(x, y, 22, Component.literal("<"), () -> show(index - 1)).active = index > 0;
		button(x + 79, y, 22, Component.literal(">"), () -> show(index + 1)).active = index + 1 < size;
		if (w >= 266) {
			button(x + 104, y, 20, Component.literal("<<"), () -> reorder(-1)).active = index > 0;
			button(x + 126, y, 20, Component.literal(">>"), () -> reorder(1)).active = index + 1 < size;
		}
		button(x + w - 115, y, 55, "add", () -> {
			add.run();
			show(size);
		}).active = size < max;
		button(x + w - 57, y, 57, "delete", () -> {
			remove.run();
			show(Math.min(index, size - 2));
		}).active = size > (tab == 1 ? 1 : 0);
	}

	private void reorder(int delta) {
		int next = index + delta;
		Collections.swap(tab == 1 ? goals : rewards, index, next);
		show(next);
	}

	private EditBox number(int nx, int ny, int nw, int n, Consumer<Integer> change) {
		var box = input(nx, ny, nw, "amount", Integer.toString(n), 7, s -> change.accept(s.isEmpty() ? 0 : Integer.parseInt(s)));
		box.setFilter(s -> s.matches("[0-9]{0,7}"));
		return box;
	}

	private void goal() {
		pager(goals.size(), QuestBook.MAX_GOALS, () -> goals.add(new Goal(Kind.HAVE, "minecraft:iron_ingot", 1)), () -> goals.remove(index));
		Goal goal = goals.get(index);
		Kind type = goal.type();
		if ((type.item() || type == Kind.CHECK) && bottom - y >= 137) {
			button(x, y + 90, w - 104, "batch.product", this::products);
			button(x + w - 100, y + 90, 100, "batch.use_icon", () -> {
				goals.set(index, new Goal(type.item() ? type : Kind.HAVE, icon.strip(), Math.max(1, goals.get(index).count())));
				rebuildWidgets();
			});
		}
		button(x, y + 34, w - 88, t(kind(type)).copy().append("   v"), () -> {
			var kinds = new ArrayList<Choice>();
			for (var kind : Kind.values()) {
				kinds.add(new Choice(t(kind(kind)), kind.name(), kind.ordinal()));
			}
			pick(x, y + 34, w - 88, "type", kinds, c -> {
				Kind next = Kind.values()[c.index()];
				if (next != type) {
					String key = type.item() && next.item() ? goals.get(index).target() : "";
					goals.set(index, new Goal(next, key, next.single() ? 1 : Math.max(1, goals.get(index).count())));
					rebuildWidgets();
				}
			});
		});
		number(x + w - 84, y + 34, 84, goal.count(),
			n -> goals.set(index, new Goal(type, goals.get(index).target(), n))).setEditable(!type.single());
		if (type != Kind.CHECK) {
			boolean picker = type != Kind.ADVANCEMENT && type != Kind.SIGNAL;
			input(x, y + 68, picker ? w - 61 : w, "target", goal.target(), 128,
				key -> goals.set(index, new Goal(type, key.strip(), goals.get(index).count())));
			if (picker) {
				button(x + w - 57, y + 68, 57, "choose", () -> targets(x, y + 68, w, type, value -> {
					int count = goals.get(index).count();
					goals.set(index, new Goal(type, value, count));
					rebuildWidgets();
				}));
			}
		}
	}

	private void reward() {
		pager(rewards.size(), QuestBook.MAX_REWARDS, () -> rewards.add(new Reward("minecraft:bread", 1)), () -> rewards.remove(index));
		if (!rewards.isEmpty()) {
			Reward reward = rewards.get(index);
			input(x + 21, y + 35, w - 81, "item", reward.item(), 128,
				key -> rewards.set(index, new Reward(key.strip(), rewards.get(index).count())));
			button(x + w - 56, y + 35, 56, "choose", () -> items(x, y + 35, key -> {
				rewards.set(index, new Reward(key, rewards.get(index).count()));
				rebuildWidgets();
			}));
			number(x, y + 70, w / 2 - 4, reward.count(), n -> rewards.set(index, new Reward(rewards.get(index).item(), n)));
		}
		number(x + w / 2, y + 70, w / 2, xp, n -> xp = n);
	}

	private void links() {
		int rows = Math.max(1, (bottom - y - 78) / 21);
		var key = input(x + 67, bottom - 47, w - 67, "batch.id", id, 64, value -> id = value);
		key.setEditable(creating);
		key.setFilter(value -> value.matches("[a-z0-9_./-]{0,64}"));
		index = Math.min(index, Math.max(0, links.size() - 1));
		button(x, y, 22, Component.literal("<"), () -> show(index - rows)).active = index > 0;
		button(x + 79, y, 22, Component.literal(">"), () -> show(index + rows)).active = index + rows < links.size();
		button(x + w - 104, y, 104, "link.add", () -> {
			var options = new ArrayList<Choice>();
			for (var q : QuestClient.book.quests()) {
				if (!id.equals(q.id()) && !links.contains(q.id())) {
					options.add(new Choice(label(q.title()).copy().append(" / ").append(chapterName(q.chapter())),
						q.id(), options.size(), icon(q.icon())));
				}
			}
			pick(x, y, w, "links", options, choice -> {
				links.add(choice.searchKey());
				show((links.size() - 1) / rows * rows);
			});
		}).active = links.size() < QuestBook.MAX_LINKS;
		for (int i = index; i < Math.min(links.size(), index + rows); i++) {
			String id = links.get(i);
			var q = QuestClient.book.get(id);
			int yy = y + 24 + 21 * (i - index);
			Component name = q == null ? Component.literal(id) : label(q.title()).copy().append("  /  ").append(chapterName(q.chapter()));
			button(x, yy, w - 62, name, () -> {}).active = false;
			button(x + w - 58, yy, 58, "unlink", () -> {
				links.remove(id);
				show(Math.min(index, Math.max(0, links.size() - rows)));
			});
		}
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if (!waiting && hasControlDown() && key == GLFW.GLFW_KEY_S) {
			save();
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	private void save() {
		if (!revision.equals(QuestClient.revision)) {
			notice("error.stale", RED);
			return;
		}
		try {
			var quest = draft();
			QuestBook.require(!creating || QuestClient.book.get(id) == null, "id");
			if (!source.chapter().equals(quest.chapter())) {
				quest = QuestScreen.space(quest);
			}
			((QuestScreen) parent).save(quest);
			waiting = true;
			sent = System.currentTimeMillis();
			rebuildWidgets();
		} catch (IllegalArgumentException e) {
			notice("error." + e.getMessage(), RED);
		}
	}

	@Override
	void update(String action, String message, boolean refresh) {
		super.update(action, message, refresh);
		if (waiting && action.equals("saved")) {
			waiting = false;
			((QuestScreen) parent).acknowledge();
			minecraft.setScreen(parent);
			((QuestScreen) parent).jump(id);
			((QuestScreen) parent).notice("saved", MINT);
		} else if (action.equals("error") || refresh) {
			waiting = false;
			((QuestScreen) parent).rejected();
			if (refresh) {
				notice("error.stale", RED);
			}
			rebuildWidgets();
		}
	}

	@Override
	public void tick() {
		if (waiting && System.currentTimeMillis() - sent > 10000) {
			waiting = false;
			rebuildWidgets();
			notice("error.channel", RED);
		}
	}

	@Override
	public void onClose() {
		if (waiting) {
			return;
		}
		if (draft().equals(source)) {
			super.onClose();
		} else {
			confirm(t("discard"), t("discard.info"), super::onClose);
		}
	}

	@Override
	void paint(GuiGraphics g, int mx, int my) {
		pageTitle(g);
		switch (tab) {
			case 0 -> {
				line(g, t("name"), x, y, w / 2 - 4, DIM);
				line(g, t("chapter"), x + w / 2, y, w / 2, DIM);
				line(g, t("icon"), x, y + 34, w, DIM);
				line(g, t("frame"), x + w - 71, y + 34, 71, DIM);
				g.renderItem(icon(icon), x, y + 46);
				line(g, t("description"), x, y + 67, w, DIM);
			}
			case 1 -> {
				var type = goals.get(index).type();
				line(g, t("type"), x, y + 23, w - 87, DIM);
				line(g, t("amount"), x + w - 84, y + 23, 84, DIM);
				if (type != Kind.CHECK) {
					line(g, t("target"), x, y + 57, w, DIM);
				}
				int ty = y + ((type.item() || type == Kind.CHECK) && bottom - y >= 137 ? 113 : 92);
				for (var line : font.split(t("hint." + kind(type)), w)) {
					if (ty <= bottom - 35) {
						g.drawString(font, line, x, ty, BLUE, false);
					}
					ty += 11;
				}
			}
			case 2 -> {
				if (!rewards.isEmpty()) {
					line(g, t("item"), x, y + 24, w, DIM);
					g.renderItem(icon(rewards.get(index).item()), x, y + 36);
					line(g, t("amount"), x, y + 59, w / 2 - 4, DIM);
				} else {
					line(g, t("no.items"), x, y + 31, w, DIM);
				}
				line(g, t("xp"), x + w / 2, y + 59, w / 2, DIM);
				line(g, t("personal"), x, y + 96, w, BLUE);
			}
			case 3 -> {
				line(g, t("batch.id"), x, bottom - 42, 65, DIM);
				if (links.isEmpty()) {
					line(g, t("no.links"), x, y + 32, w, DIM);
				}
			}
		}
		if (waiting) {
			g.fill(left + 3, top + 31, right - 3, bottom - 3, 0xCC061424);
		}
	}

	private void pageTitle(GuiGraphics g) {
		int accent = GOLD;
		int step = (w + 3) / TABS.length;
		var geo = OrbitalGeometry.widget(g, 0);
		QuestArt.compass(geo, x + 10, top + 15, accent);
		geo.beam(x, top + 53, w, .8F, QuestArt.BORDER);
		geo.glow(x + (tab + .5F) * step, top + 53, step * .46F, 5, 0x4AFFCA85);
		geo.beam(x + tab * step, top + 53, step - 3, 1.5F, accent);
		geo.finish();
		line(g, waiting ? t("saving") : title, x + 29, top + 11, w - 143, GOLD);
		if (tab != 0) {
			int size = tab == 1 ? goals.size() : tab == 2 ? rewards.size() : links.size();
			String count = tab == 3 ? size + " / " + QuestBook.MAX_LINKS : (size == 0 ? 0 : index + 1) + " / " + size;
			g.drawCenteredString(font, count, x + 50, y + 5, BLUE);
		}
		line(g, t("global"), x, bottom - 16, w, GOLD);
	}
}
