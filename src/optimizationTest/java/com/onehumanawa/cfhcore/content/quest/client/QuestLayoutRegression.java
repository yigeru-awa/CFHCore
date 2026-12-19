package com.onehumanawa.cfhcore.content.quest.client;

import java.util.HashMap;
import java.util.List;
import java.util.Set;

import com.onehumanawa.cfhcore.content.quest.QuestBook;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Chapter;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Frame;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Goal;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Kind;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Plan;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;
import com.onehumanawa.cfhcore.content.quest.QuestPatch;

/** Check batch operations across serialization and undo without initializing the game client. */
public final class QuestLayoutRegression {
	private QuestLayoutRegression() {}

	private static Quest node(String id, int x, String... parents) {
		return new Quest(id, "Works", id, "", "minecraft:book", x, 0, List.of(parents),
			List.of(new Goal(Kind.HAVE, "minecraft:iron_ingot", 3)), List.of(), 0, Frame.HEXAGON);
	}

	public static void verify() {
		var a = node("a", 0);
		var b = node("b", 1, "a");
		var c = node("c", 2, "b");
		var book = new QuestBook(new Plan(1, List.of(c, a, b)));
		var linked = QuestLayout.dependencies(book, Set.of("b", "c"), Set.of("a"), true);
		if (!linked.get("b").requires().equals(List.of("a")) || !linked.get("c").requires().equals(List.of("b", "a"))) {
			throw new AssertionError("Batch links must preserve existing prerequisites without duplicates");
		}
		roundTrip(book, linked);
		if (!QuestLayout.dependencies(linked, Set.of("c"), Set.of("a"), false).json().equals(book.json())) {
			throw new AssertionError("Removing one edge changed unrelated dependencies");
		}
		var empty = new Chapter("new", "Next", "Later", "minecraft:book");
		var renamed = new Chapter("Works", "Factory", "First steps", "minecraft:iron_ingot");
		var chapters = book.withChapters(List.of(empty, renamed));
		roundTrip(book, chapters);
		var cleared = QuestLayout.delete(chapters, Set.of("a", "b", "c"));
		if (!QuestBook.parse(cleared.json()).chapters().equals(List.of(empty, renamed))) {
			throw new AssertionError("Empty chapters or metadata lost after deletion");
		}
		roundTrip(chapters, cleared.withChapters(List.of(empty)));
		reject("duplicate", () -> book.withChapters(List.of(empty, empty)));
		var pair = Set.of("b", "c");
		var moved = QuestLayout.move(book, pair, 1, 0);
		roundTrip(book, moved);
		reject("occupied", () -> QuestLayout.move(book, pair, -1, 0));
		reject("links", () -> QuestLayout.delete(book, Set.of("a", "b")));
		roundTrip(book, QuestLayout.delete(book, pair));
		var copy = QuestLayout.paste(book, List.of(c, b), "Other", 0, 0);
		var child = copy.quests().get(3);
		var parent = copy.quests().get(4);
		if (!child.requires().equals(List.of(parent.id())) || !parent.requires().equals(List.of("a"))
				|| parent.id().equals("b") || child.x() != parent.x() + 1 || !child.chapter().equals("Other")) {
			throw new AssertionError("Copied dependencies or spacing changed");
		}
		roundTrip(book, copy);
		var run = new Quest("order", "Works", "Order", "", "minecraft:book", 0, 0, List.of(),
			List.of(new Goal(Kind.SIGNAL, "test:export", 8)), List.of(), 0, Frame.AUTO);
		var log = new QuestBook(new Plan(1, List.of(run)));
		var both = QuestLayout.paste(log, List.of(run), "Other", 0, 0);
		var totals = new HashMap<String, Integer>();
		if (!both.observeSignal(totals, "test:export", 4) || both.observeSignal(totals, "test:export", 4)
				|| !both.completed(totals).isEmpty() || !both.observeSignal(totals, "test:export", 8)
				|| both.completed(totals).size() != 2) {
			throw new AssertionError("Copied production counters double-counted or failed to unlock");
		}
		var ordered = QuestLayout.arrange(moved, Set.of("a", "b", "c"));
		if (!ordered.json().equals(book.json())) {
			throw new AssertionError("Layout failed on a forward reference");
		}
		reject("cycle", () -> QuestLayout.transform(book, Set.of("a"), q -> q.link(List.of("c"))));
		var repeated = new QuestPatch.Move(0, 3, 0);
		reject("duplicate", () -> new QuestPatch(List.of(repeated, repeated), List.of(), List.of()).apply(book));
	}

	private static void roundTrip(QuestBook from, QuestBook to) {
		var forward = QuestBook.JSON.fromJson(QuestPatch.between(from, to).encode(), QuestPatch.class);
		var undo = QuestBook.JSON.fromJson(QuestPatch.between(to, from).encode(), QuestPatch.class);
		var applied = forward.apply(from);
		if (!applied.json().equals(to.json()) || !undo.apply(applied).json().equals(from.json())) {
			throw new AssertionError("Batch did not preserve quest order or IDs");
		}
	}

	private static void reject(String expected, Runnable operation) {
		try {
			operation.run();
			throw new AssertionError("Edit should fail with " + expected);
		} catch (IllegalArgumentException e) {
			if (!expected.equals(e.getMessage())) {
				throw e;
			}
		}
	}
}
