package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.UUID;

import net.minecraft.client.gui.GuiGraphics;

import com.onehumanawa.cfhcore.content.quest.QuestBook;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Chapter;

/** Chapter identifiers stay stable across title edits and preserve references from existing quests. */
final class ChapterEditor extends QuestPage {
	private final QuestScreen map;
	private final String revision = QuestClient.revision;
	private final Chapter original;
	private String titleText, subtitle, item;

	ChapterEditor(QuestScreen map, Chapter entry) {
		super(map, entry == null ? "chapter.add" : "chapter.edit");
		this.map = map;
		original = entry;
		titleText = entry == null ? "" : entry.title();
		subtitle = entry == null ? "" : entry.subtitle();
		item = entry == null ? "minecraft:book" : entry.icon();
	}

	@Override
	protected void init() {
		bounds(330, 172);
		int x = left + 10;
		setInitialFocus(input(x, top + 44, span - 20, "chapter.title", titleText, 40, value -> titleText = value));
		input(x, top + 77, span - 20, "subtitle", subtitle, 128, value -> subtitle = value);
		input(x + 20, top + 110, span - 104, "icon", item, 128, value -> item = value);
		button(right - 70, top + 110, 60, "choose", () -> items(x, top + 110, value -> {
			item = value;
			rebuildWidgets();
		}));
		button(right - 142, bottom - 28, 64, "cancel", this::onClose);
		button(right - 74, bottom - 28, 64, "save", this::save);
	}

	private void save() {
		try {
			QuestBook.require(revision.equals(QuestClient.revision) && view().editor(), "stale");
			QuestBook.require(!icon(item.strip()).isEmpty(), "icon");
			var entries = new ArrayList<>(QuestClient.book.chapters());
			String id = original == null ? UUID.randomUUID().toString() : original.id();
			var next = new Chapter(id, titleText.strip(), subtitle.strip(), item.strip());
			if (original == null) {
				entries.add(next);
			} else {
				entries.set(entries.indexOf(original), next);
			}
			map.saveChapters(QuestClient.book.withChapters(entries), id);
			onClose();
		} catch (IllegalArgumentException e) {
			notice("error." + e.getMessage(), RED);
		}
	}

	@Override
	void paint(GuiGraphics g, int mx, int my) {
		line(g, getTitle(), left + 10, top + 10, span - 20, TEXT);
		line(g, t("chapter.title"), left + 10, top + 33, span - 20, DIM);
		line(g, t("subtitle"), left + 10, top + 66, span - 20, DIM);
		line(g, t("icon"), left + 10, top + 99, span - 20, DIM);
		g.renderItem(icon(item), left + 10, top + 111);
	}
}
