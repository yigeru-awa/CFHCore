package com.onehumanawa.cfhcore.content.quest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

import com.onehumanawa.cfhcore.content.quest.QuestBook.Goal;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Kind;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;
import com.onehumanawa.cfhcore.content.quest.client.QuestLayoutRegression;

/** Exercises the same JSON records, dependency evaluator and world ledger as the server. No client bootstrap. */
public final class QuestRegression {
	private QuestRegression() {}

	public static void main(String[] args) throws IOException {
		try (var in = QuestRegression.class.getResourceAsStream("/data/cfhcore/quests/book.json")) {
			var book = QuestBook.parse(new String(Objects.requireNonNull(in).readAllBytes(), StandardCharsets.UTF_8));
			check(book.chapters().stream().map(QuestBook.Chapter::id).toList().equals(List.of(
				"arrival", "steam", "precision", "data", "programming", "reality", "transcendence")),
				"Unexpected campaign chapters");
			check(book.chapters().stream().skip(3).allMatch(c -> c.icon().equals("minecraft:book")),
				"Unexpected placeholder chapter icon");
			check(book.get("steam24").requires().containsAll(List.of("steam18", "steam23")),
				"Commissioning requires both feed water and an engine");
			check(book.get("steam25").requires().equals(List.of("steam24")), "Shift report must follow commissioning");
			check(book.get("steam24").goals().stream().anyMatch(g -> g.type() == Kind.ADVANCEMENT
				&& g.target().equals("create:steam_engine")), "Missing commissioning check");
			walkCampaign(book);
			var empty = new QuestBook(new QuestBook.Plan(1, List.of()));
			var first = entry("first", 0, List.of(), Kind.SIGNAL, 1);
			var edited = empty.change(first.id(), first);
			check(edited.change(first.id(), null).quests().isEmpty(), "Could not remove the last quest");
			conflict(book);
		}
		graph();
		rewardAndFinish();
		QuestLayoutRegression.verify();
		team();
		System.out.println("Quest campaign, graph, edit conflicts and shared ledger verified.");
	}

	private static void conflict(QuestBook book) throws IOException {
		Path temp = Files.createTempDirectory(Files.createDirectories(Path.of(".temp")), "quest-regression-");
		Path file = temp.resolve("quests.json");
		try {
			var editor = new QuestFiles(file);
			editor.write(book);
			check(QuestBook.parse(Files.readString(file)).json().equals(book.json()), "Disk round trip changed the book");
			String external = Files.readString(file) + "\n";
			Files.writeString(file, external);
			try {
				editor.write(book);
				throw new AssertionError("An external edit was lost");
			} catch (IllegalArgumentException e) {
				check("stale".equals(e.getMessage()) && Files.readString(file).equals(external), "File conflict ignored");
			}
		} finally {
			Files.deleteIfExists(file);
			Files.deleteIfExists(temp);
		}
	}

	private static void walkCampaign(QuestBook book) {
		var counts = new HashMap<String, Integer>();
		for (int round = 0; round < book.quests().size(); round++) {
			for (Kind kind : Kind.values()) {
				book.advance(counts, kind, Goal::count);
			}
			if (book.completed(counts).size() == book.quests().size()) {
				return;
			}
		}
		throw new AssertionError("Bundled campaign has no complete route");
	}

	private static Quest entry(String id, int x, List<String> links, Kind type, int count) {
		return new Quest(id, "Test", id, "", "minecraft:book", x, 0, links,
			List.of(new Goal(type, "test:work", count)), List.of(new QuestBook.Reward("minecraft:bread", 1)), QuestBook.Frame.AUTO);
	}

	private static void rewardAndFinish() {
		var root = entry("start", 0, List.of(), Kind.CRAFT, 4);
		var target = entry("target", 1, List.of("start"), Kind.SIGNAL, 3);
		var other = entry("other", 2, List.of("start"), Kind.CRAFT, 2);
		var book = new QuestBook(new QuestBook.Plan(1, List.of(target, other, root)));
		var reward = new QuestBook.Reward("minecraft:iron_ingot", 2);
		var edited = new Quest(target.id(), target.chapter(), target.title(), target.description(), target.icon(),
			target.x(), target.y(), target.requires(), target.goals(), List.of(reward), target.frame());
		var empty = new Quest(target.id(), target.chapter(), target.title(), target.description(), target.icon(),
			target.x(), target.y(), target.requires(), target.goals(), List.of(), target.frame());
		var legacy = QuestBook.JSON.toJson(empty).replaceFirst("\\{", "{\"xp\":25,");
		check(!QuestBook.JSON.fromJson(legacy, Quest.class).pays(), "Legacy experience must not create a claim");
		book = book.change(target.id(), empty);
		var patch = QuestPatch.between(book, book.change(target.id(), edited));
		var saved = QuestBook.JSON.fromJson(patch.encode(), QuestPatch.class).apply(book);
		check(saved.get("target").rewards().equals(List.of(reward)), "Item reward lost in editor patch");
		var ledger = new QuestLedger();
		ledger.identify("a", "Alpha");
		reject("locked", () -> ledger.finish(saved, "a", "target", false));
		check(ledger.progress("a").isEmpty(), "Rejected completion changed progress");
		ledger.finish(saved, "a", "target", true);
		check(saved.completed(ledger.progress("a")).size() == 2, "Finished an unrelated quest");
		check(ledger.claim(saved, "a", "target").rewards().equals(List.of(reward)), "Reward unavailable after completion");
		reject("complete", () -> ledger.finish(saved, "a", "target", true));
		reject("claimed", () -> ledger.claim(saved, "a", "target"));
	}

	private static void graph() {
		var first = entry("a", 0, List.of(), Kind.SIGNAL, 1);
		var next = entry("b", 1, List.of("a"), Kind.SIGNAL, 1);
		var book = new QuestBook(new QuestBook.Plan(1, List.of(next, first)));
		var counts = new HashMap<String, Integer>();
		book.advance(counts, Kind.SIGNAL, g -> 10);
		check(book.completed(counts).size() == 1, "One event counted towards a locked quest");
		reject("cycle", () -> book.change("a", entry("a", 0, List.of("b"), Kind.SIGNAL, 1)));
		reject("links", () -> book.change("a", null));
		var edited = book.change("b", next.move(3, 2));
		check(QuestBook.parse(edited.json()).get("b").x() == 3 && book.get("b").x() == 1, "Edit mutated previous book");
	}

	private static void team() {
		var effort = entry("effort", 0, List.of(), Kind.CRAFT, 10);
		var stock = entry("stock", 1, List.of(), Kind.HAVE, 4);
		var book = new QuestBook(new QuestBook.Plan(1, List.of(effort, stock)));
		var ledger = new QuestLedger();
		ledger.identify("a", "Alpha");
		ledger.identify("b", "Beta");
		ledger.create("a", "Workshop");
		String team = ledger.scope("a");
		book.advance(ledger.progress("a"), Kind.CRAFT, g -> 2);
		book.advance(ledger.progress("b"), Kind.CRAFT, g -> 3);
		ledger.invite("a", "b", 0);
		reject("expired", () -> ledger.reply("b", team, true, QuestLedger.INVITE_MS));
		ledger.reply("b", team, true, 1);
		book.advance(ledger.progress("a"), Kind.CRAFT, g -> 3);
		ledger.leave("b", "b");
		ledger.invite("a", "b", 2);
		ledger.reply("b", team, true, 3);
		reject("locked", () -> ledger.claim(book, "b", "effort"));
		reject("leader", () -> ledger.disband("b"));
		book.advance(ledger.progress("b"), Kind.CRAFT, g -> 4);
		book.advance(ledger.progress("a"), Kind.HAVE, g -> 2);
		book.advance(ledger.progress("b"), Kind.HAVE, g -> 2);
		reject("locked", () -> ledger.claim(book, "a", "stock"));
		ledger.claim(book, "a", "effort");
		ledger.pin("b", "stock");
		var restored = QuestBook.JSON.fromJson(QuestBook.JSON.toJson(ledger), QuestLedger.class);
		check(restored.view("b", false, book, 4).equals(ledger.view("b", false, book, 4)), "World save changed the team view");
		restored.transfer("a", "b");
		restored.disband("b");
		check(restored.claimAll(book, "b").equals(List.of(effort)), "Bulk claims included an unfinished objective");
		check(restored.claimAll(book, "b").isEmpty(), "Bulk claims duplicated rewards");
		reject("claimed", () -> restored.claim(book, "a", "effort"));
		check(restored.scope("a").isEmpty() && restored.scope("b").isEmpty(), "Disband left a dangling membership");
	}

	private static void check(boolean valid, String reason) {
		if (!valid) {
			throw new AssertionError(reason);
		}
	}

	private static void reject(String message, Runnable action) {
		try {
			action.run();
			throw new AssertionError("Expected rejection: " + message);
		} catch (IllegalArgumentException e) {
			check(message.equals(e.getMessage()), "Unexpected failure: " + e);
		}
	}
}
