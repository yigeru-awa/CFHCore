package com.onehumanawa.cfhcore.content.quest.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.google.gson.JsonParseException;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.loading.FMLPaths;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.quest.QuestBook;

/** Client-only reading position, independent of team progress and the HUD pin. */
final class QuestBookmark {
	record Position(String chapter, String quest, int zoom, boolean labels, double x, double y) {}

	private final Path file;
	private Position previous;

	QuestBookmark(Minecraft client) {
		var local = client.getSingleplayerServer();
		var remote = client.getCurrentServer();
		String world = local != null ? "local:" + local.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize()
			: "server:" + (remote == null ? client.getConnection().getConnection().getRemoteAddress() : remote.ip);
		String key = client.getUser().getProfileId() + "/" + world;
		var id = UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
		file = FMLPaths.CONFIGDIR.get().resolve("cfhcore/bookmarks").resolve(id + ".json");
	}

	Position load() {
		try {
			if (Files.isRegularFile(file) && Files.size(file) <= 4096) {
				var saved = QuestBook.JSON.fromJson(Files.readString(file), Position.class);
				if (saved != null && saved.chapter() != null && saved.quest() != null
						&& Math.abs(saved.x()) <= 4096 && Math.abs(saved.y()) <= 4096) {
					previous = saved;
				}
			}
		} catch (IOException | JsonParseException e) {
			CFHCore.LOGGER.warn("Cannot read quest bookmark", e);
		}
		return previous;
	}

	void save(Position position) {
		if (position.equals(previous)) {
			return;
		}
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, QuestBook.JSON.toJson(position));
			previous = position;
		} catch (IOException e) {
			CFHCore.LOGGER.warn("Cannot save quest bookmark", e);
		}
	}
}
