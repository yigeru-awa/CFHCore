package com.onehumanawa.cfhcore.content.quest;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

import com.google.gson.GsonBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Items;

import net.neoforged.fml.loading.FMLPaths;

import com.onehumanawa.cfhcore.content.quest.QuestBook.Kind;

/** The bundled journal stays read-only. The first edit creates an instance override for future worlds. */
final class QuestFiles {
	private static final int LIMIT = 1024 * 1024;
	private final Path file;
	private byte[] original;

	QuestFiles() {
		this(FMLPaths.CONFIGDIR.get().resolve("cfhcore/quests.json"));
	}

	QuestFiles(Path file) {
		this.file = file;
	}

	QuestBook load(MinecraftServer server) throws IOException {
		byte[] source = disk();
		byte[] raw = source;
		if (raw == null) {
			try (InputStream in = QuestFiles.class.getResourceAsStream("/data/cfhcore/quests/book.json")) {
				if (in == null) {
					throw new IOException("Missing bundled quest book");
				}
				raw = in.readNBytes(LIMIT + 1);
			}
		}
		QuestBook book = QuestBook.parse(new String(raw, StandardCharsets.UTF_8));
		validate(server, book);
		original = source;
		return book;
	}

	void save(MinecraftServer server, QuestBook book) throws IOException {
		validate(server, book);
		write(book);
	}

	void write(QuestBook book) throws IOException {
		var pretty = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();
		String text = pretty.toJson(new QuestBook.Plan(1, book.quests(), book.chapters())) + "\n";
		byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
		QuestBook.require(bytes.length <= LIMIT, "size");
		Files.createDirectories(file.getParent());
		QuestBook.require(Arrays.equals(original, disk()), "stale");
		Path temp = Files.createTempFile(file.getParent(), ".quests-", ".tmp");
		try {
			Files.write(temp, bytes);
			Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			original = bytes;
		} finally {
			Files.deleteIfExists(temp);
		}
	}

	private byte[] disk() throws IOException {
		QuestBook.require(!Files.isSymbolicLink(file.getParent()) && !Files.isSymbolicLink(file), "io");
		if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) {
			return null;
		}
		try (InputStream in = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
			byte[] bytes = in.readNBytes(LIMIT + 1);
			QuestBook.require(bytes.length <= LIMIT, "size");
			return bytes;
		}
	}

	private static void validate(MinecraftServer server, QuestBook book) {
		for (var chapter : book.chapters()) {
			QuestBook.require(item(chapter.icon()), "icon");
		}
		for (var quest : book.quests()) {
			QuestBook.require(item(quest.icon()), "icon");
			for (var reward : quest.rewards()) {
				QuestBook.require(item(reward.item()), "reward");
			}
			for (var goal : quest.goals()) {
				Kind type = goal.type();
				if (type.item()) {
					QuestBook.require(goal.target().startsWith("#") || item(goal.target()), "target");
				} else if (type != Kind.CHECK) {
					ResourceLocation key = ResourceLocation.parse(goal.target());
					QuestBook.require(switch (type) {
						case BREAK -> BuiltInRegistries.BLOCK.containsKey(key);
						case KILL -> BuiltInRegistries.ENTITY_TYPE.containsKey(key);
						case ADVANCEMENT -> server.getAdvancements().get(key) != null;
						case VISIT -> server.levelKeys().stream().anyMatch(level -> level.location().equals(key));
						default -> true;
					}, "target");
				}
			}
		}
	}

	private static boolean item(String id) {
		return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).filter(item -> item != Items.AIR).isPresent();
	}
}
