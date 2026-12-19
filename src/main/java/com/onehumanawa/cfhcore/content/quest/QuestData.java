package com.onehumanawa.cfhcore.content.quest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.net.QuestNetwork;

/** One ledger per save, independent of dimension. Transient dirty recipients are flushed together on the server thread. */
public final class QuestData extends SavedData {
	private static final Factory<QuestData> FACTORY = new Factory<>(QuestData::new, QuestData::read);
	private final QuestFiles files = new QuestFiles();
	private final Set<String> pending = new HashSet<>();
	private final Map<String, Integer> lastRequest = new HashMap<>();
	private QuestLedger ledger = new QuestLedger();
	private QuestBook book;
	private String revision;
	private boolean damaged;

	private QuestData() {}

	public static QuestData get(MinecraftServer server) {
		QuestData data = server.overworld().getDataStorage().computeIfAbsent(FACTORY, "cfhcore_quests");
		if (data.revision == null) {
			data.revision = "";
			try {
				data.reload(server);
			} catch (Exception e) {
				CFHCore.LOGGER.error("Cannot load CFHCore quests. Correct the book and reload it.", e);
			}
		}
		return data;
	}

	private static QuestData read(CompoundTag tag, HolderLookup.Provider registries) {
		QuestData data = new QuestData();
		try {
			String json = new String(tag.getByteArray("Ledger"), StandardCharsets.UTF_8);
			QuestLedger loaded = QuestBook.JSON.fromJson(json, QuestLedger.class);
			if (loaded == null || tag.getInt("Version") != 1) {
				throw new IllegalArgumentException("Unrecognized quest ledger");
			}
			data.ledger = loaded;
		} catch (RuntimeException e) {
			data.damaged = true;
			CFHCore.LOGGER.error("Cannot read the quest ledger. Refusing to replace it.", e);
		}
		return data;
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		tag.putInt("Version", 1);
		tag.putByteArray("Ledger", QuestBook.JSON.toJson(ledger).getBytes(StandardCharsets.UTF_8));
		return tag;
	}

	public void reload(MinecraftServer server) throws IOException {
		QuestBook.require(!damaged, "io");
		book = files.load(server);
		revision = UUID.randomUUID().toString();
	}

	public boolean ready() {
		return book != null && !damaged;
	}

	public static boolean editor(ServerPlayer player) {
		return player.hasPermissions(2) || player.server.isSingleplayerOwner(player.getGameProfile());
	}

	public QuestBook book() {
		return book;
	}

	public QuestLedger ledger() {
		return ledger;
	}

	public String revision() {
		return revision;
	}

	public boolean allow(String id, int tick) {
		Integer previous = lastRequest.get(id);
		if (previous != null && tick == previous) {
			return false;
		}
		lastRequest.put(id, tick);
		return true;
	}

	public void edit(ServerPlayer player, String id, String json) throws IOException {
		QuestBook.require(editor(player), "permission");
		var replacement = json.isEmpty() ? null : QuestBook.JSON.fromJson(json, QuestBook.Quest.class);
		QuestBook.require(json.isEmpty() || replacement != null, "fields");
		publish(player, book.change(id, replacement));
	}

	/** The request handler checks the revision and team before any index-based edit reaches the book. */
	public void patch(ServerPlayer player, String json) throws IOException {
		QuestBook.require(editor(player), "permission");
		QuestBook.require(json.getBytes(StandardCharsets.UTF_8).length <= QuestPatch.LIMIT, "batch");
		QuestPatch patch = QuestBook.JSON.fromJson(json, QuestPatch.class);
		QuestBook.require(patch != null, "fields");
		publish(player, patch.apply(book));
	}

	private void publish(ServerPlayer player, QuestBook update) throws IOException {
		files.save(player.server, update);
		book = update;
		revision = UUID.randomUUID().toString();
	}

	public void changed(String player) {
		setDirty();
		pending.addAll(ledger.members(player));
	}

	public void sync(ServerPlayer player, boolean includeBook, String action, String message) {
		if (!ready() || !QuestNetwork.supported(player)) {
			return;
		}
		String id = player.getStringUUID();
		if (ledger.identify(id, player.getGameProfile().getName())) {
			setDirty();
		}
		pending.remove(id);
		var view = ledger.view(id, editor(player), book, System.currentTimeMillis());
		QuestNetwork.send(player, revision, includeBook ? book.json() : "", QuestBook.JSON.toJson(view), action, message);
	}

	public void broadcast(MinecraftServer server, boolean includeBook) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			sync(player, includeBook, "", "");
		}
	}

	public void flush(MinecraftServer server) {
		if (!pending.isEmpty()) {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (pending.contains(player.getStringUUID())) {
					sync(player, false, "", "");
				}
			}
			pending.clear();
		}
	}
}
