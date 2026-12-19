package com.onehumanawa.cfhcore.content.slate.quests.server;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import com.google.gson.JsonParser;

import com.onehumanawa.cfhcore.content.slate.quests.client.text.RichTextRegression;
import com.onehumanawa.cfhcore.content.slate.quests.model.BookJson;
import com.onehumanawa.cfhcore.content.slate.quests.model.Ids;
import com.onehumanawa.cfhcore.content.slate.quests.model.Task;

public final class SlateRegression {
	public static void main(String[] args) throws Exception {
		RichTextRegression.verify();
		Path root = Files.createTempDirectory(Files.createDirectories(Path.of(args[0])), "campaign-");
		Path book = root.resolve("config/slate/quests");
		Path world = root.resolve("world");
		if (args.length > 1) {
			Path instance = Path.of(args[1]);
			Files.copy(instance.resolve("config/cfhcore/quests.json"),
					Files.createDirectories(root.resolve("config/cfhcore")).resolve("quests.json"));
			Files.copy(instance.resolve("saves/Chapter One Test/data/cfhcore_quests.dat"),
					Files.createDirectories(world.resolve("data")).resolve("cfhcore_quests.dat"));
		}
		CampaignImport.install(book, world);
		var loaded = BookJson.load(book);
		Set<String> keys = new HashSet<>(), deps = new HashSet<>(), signals = new HashSet<>();
		for (var chapter : loaded.chapters.values()) {
			for (var quest : chapter.quests) {
				keys.add(Ids.key(chapter, quest));
				deps.addAll(quest.deps);
				for (var task : quest.tasks) {
					if (task.is(Task.CUSTOM)) signals.add(task.value);
				}
			}
		}
		if (keys.size() != (args.length > 1 ? 67 : 93) || deps.isEmpty() || !keys.containsAll(deps)
				|| signals.size() != (args.length > 1 ? 5 : 6))
			throw new AssertionError(keys.size() + " quests, signals: " + signals);
		Path head = book.resolve("book.json");
		String edit = Files.readString(head) + "\n";
		Files.writeString(head, edit);
		CampaignImport.install(book, world);
		if (!Files.readString(head).equals(edit)) throw new AssertionError("Overwrote editor changes");
		if (args.length > 1) {
			try (var files = Files.list(world.resolve("slate/quests/progress"))) {
				var quests = JsonParser.parseString(Files.readString(files.findFirst().orElseThrow()))
						.getAsJsonObject().getAsJsonObject("quests");
				long done = quests.entrySet().stream()
					.filter(e -> e.getValue().getAsJsonObject().get("done").getAsBoolean()).count();
				long claimed = quests.entrySet().stream().filter(e -> !e.getValue().getAsJsonObject()
						.getAsJsonObject("claims").isEmpty()).count();
				if (done != 55 || claimed != 47 || !keys.containsAll(quests.keySet()))
					throw new AssertionError("Completed: " + done + ", claimed rewards: " + claimed);
				System.out.println("Migrated completed quests: " + done);
			}
		}
	}
}
