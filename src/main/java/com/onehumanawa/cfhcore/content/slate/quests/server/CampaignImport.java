package com.onehumanawa.cfhcore.content.slate.quests.server;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import com.onehumanawa.cfhcore.content.slate.quests.model.BookJson;
import com.onehumanawa.cfhcore.content.slate.quests.model.Chapter;
import com.onehumanawa.cfhcore.content.slate.quests.model.Ids;
import com.onehumanawa.cfhcore.content.slate.quests.model.Quest;
import com.onehumanawa.cfhcore.content.slate.quests.model.QuestBook;
import com.onehumanawa.cfhcore.content.slate.quests.model.Reward;
import com.onehumanawa.cfhcore.content.slate.quests.model.Task;

/** First-run conversion only. Publish each directory after writing it completely; never replace Slate edits. */
final class CampaignImport {
	private record Plan(int version, List<Chapter> chapters, List<Node> quests) {}
	private record Node(String id, String chapter, String title, String description, String icon, int x, int y,
			String frame, List<String> requires, List<Goal> goals, List<Reward> rewards) {}
	private record Goal(String type, String target, long count) {}
	private record Ledger(Map<UUID, Profile> profiles, Map<String, Group> teams) {}
	private record Profile(String team, Map<String, Long> solo, Set<String> claimed) {}
	private record Group(Map<String, Long> progress) {}

	private CampaignImport() {}

	static void install(Path book, Path world) {
		try {
			Path ledger = world.resolve("data/cfhcore_quests.dat");
			Path progress = world.resolve("slate/quests/progress");
			boolean migrate = Files.isRegularFile(ledger) && Files.notExists(progress);
			if (BookJson.exists(book) && !migrate) {
				return;
			}
			Path override = book.getParent().getParent().resolve("cfhcore/quests.json");
			String json = Files.exists(override) ? Files.readString(override) : resource("/data/cfhcore/quests/book.json");
			Plan plan = BookJson.GSON.fromJson(json, Plan.class);
			if (plan.version != 1) {
				throw new IOException("Unknown CFHCore campaign version");
			}
			if (!BookJson.exists(book)) {
				seed(plan, book);
			}
			if (migrate) {
				var data = NbtIo.readCompressed(ledger, NbtAccounter.create(32L << 20)).getCompound("data");
				if (data.getInt("Version") != 1) {
					throw new IOException("Unknown CFHCore ledger version");
				}
				String text = new String(data.getByteArray("Ledger"), StandardCharsets.UTF_8);
				importProgress(plan, BookJson.GSON.fromJson(text, Ledger.class), progress);
			}
		} catch (IOException ex) {
			throw new UncheckedIOException("Cannot import CFHCore campaign", ex);
		}
	}

	private static String resource(String name) throws IOException {
		try (var in = CampaignImport.class.getResourceAsStream(name)) {
			if (in == null) {
				throw new IOException("Missing " + name);
			}
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private static String label(JsonObject lang, String key) {
		if (key == null || !key.startsWith("@")) {
			return key == null ? "" : key;
		}
		return lang.get("cfhcore.quests." + key.substring(1)).getAsString();
	}

	private static void seed(Plan plan, Path path) throws IOException {
		var en = JsonParser.parseString(resource("/assets/cfhcore/lang/en_us.json")).getAsJsonObject();
		var zh = JsonParser.parseString(resource("/assets/cfhcore/lang/zh_cn.json")).getAsJsonObject();
		var words = new JsonObject();
		var book = new QuestBook();
		book.title = "Create: Forge of Horizons";
		book.advancements = false;
		Map<String, String> ids = new HashMap<>();
		for (Node node : plan.quests) {
			ids.put(node.id, Ids.key(node.chapter, node.id));
		}
		for (Chapter chapter : plan.chapters) {
			String prefix = "chapter." + chapter.id + ".";
			words.addProperty(prefix + "title", label(zh, chapter.title));
			words.addProperty(prefix + "subtitle", label(zh, chapter.subtitle));
			chapter.title = label(en, chapter.title);
			chapter.subtitle = label(en, chapter.subtitle);
			chapter.order = book.chapters.size();
			book.chapters.put(chapter.id, chapter);
		}
		for (Node node : plan.quests) {
			Quest q = new Quest();
			q.id = node.id;
			q.icon = node.icon;
			q.x = node.x;
			q.y = node.y;
			q.shape = "AUTO".equals(node.frame) ? Quest.Shape.CIRCLE : Quest.Shape.valueOf(node.frame);
			q.title = label(en, node.title);
			q.description.addAll(label(en, node.description).lines().toList());
			String prefix = "quest." + ids.get(q.id) + ".";
			words.addProperty(prefix + "title", label(zh, node.title));
			words.add(prefix + "description", BookJson.GSON.toJsonTree(label(zh, node.description).lines().toList()));
			for (String parent : node.requires) {
				if (!ids.containsKey(parent)) {
					throw new IOException("Unknown dependency " + parent);
				}
				q.deps.add(ids.get(parent));
			}
			for (Goal goal : node.goals) {
				Task task = new Task();
				task.count = goal.count;
				task.type = switch (goal.type) {
					case "CHECK" -> Task.CHECKMARK;
					case "HAVE", "SUBMIT" -> Task.ITEM;
					case "CRAFT" -> Task.CRAFT;
					case "ADVANCEMENT" -> Task.ADVANCEMENT;
					case "BREAK" -> Task.BREAK;
					case "KILL" -> Task.KILL;
					case "VISIT" -> Task.LOCATION;
					case "SIGNAL" -> Task.CUSTOM;
					default -> throw new IOException("Unsupported objective " + goal.type);
				};
				switch (task.type) {
					case Task.ITEM, Task.CRAFT -> task.item = goal.target;
					case Task.ADVANCEMENT -> task.advancement = goal.target;
					case Task.KILL -> task.entity = goal.target;
					case Task.BREAK -> task.block = goal.target;
					case Task.LOCATION -> task.dimension = goal.target;
					case Task.CUSTOM -> {
						task.value = goal.target;
						task.icon = q.icon;
						task.title = q.title;
						words.addProperty("task." + ids.get(q.id) + "." + q.tasks.size() + ".title", label(zh, node.title));
					}
				}
				task.consume = goal.type.equals("SUBMIT");
				q.tasks.add(task);
			}
			for (Reward reward : node.rewards) {
				reward.type = Reward.ITEM;
				q.rewards.add(reward);
			}
			book.chapters.get(node.chapter).quests.add(q);
		}
		Path stage = Files.createTempDirectory(Files.createDirectories(path.getParent()), ".campaign-");
		BookJson.save(stage, book);
		Files.writeString(Files.createDirectory(stage.resolve("lang")).resolve("zh_cn.json"), BookJson.PRETTY.toJson(words));
		if (BookJson.load(stage).questCount() != plan.quests.size()) {
			throw new IOException("Incomplete Slate campaign");
		}
		Files.move(stage, path);
	}

	private static void importProgress(Plan plan, Ledger ledger, Path path) throws IOException {
		Path stage = Files.createTempDirectory(Files.createDirectories(path.getParent()), ".progress-");
		for (var entry : ledger.profiles.entrySet()) {
			UUID id = entry.getKey();
			Profile player = entry.getValue();
			Group group = ledger.teams.get(player.team);
			var counts = group == null ? player.solo : group.progress;
			Map<String, QuestProgress> quests = new HashMap<>();
			for (Node node : plan.quests) {
				var progress = new QuestProgress();
				boolean complete = true;
				for (int i = 0; i < node.goals.size(); i++) {
					var goal = node.goals.get(i);
					long count = counts.getOrDefault(node.id + ":" + goal.type + ":" + goal.target, 0L);
					progress.task(i, count);
					complete &= count >= goal.count;
				}
				progress.done = complete;
				progress.times = complete ? 1 : 0;
				if (player.claimed.contains(node.id)) {
					for (int i = 0; i < node.rewards.size(); i++) {
						progress.claim(id, i);
					}
				}
				if (progress.any()) {
					quests.put(Ids.key(node.chapter, node.id), progress);
				}
			}
			var saved = Map.of("id", id.toString(), "members", List.of(id.toString()), "quests", quests);
			Files.writeString(stage.resolve(id + ".json"), BookJson.GSON.toJson(saved));
		}
		Files.move(stage, path);
	}
}
