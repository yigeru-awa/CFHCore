package com.onehumanawa.cfhcore.content.quest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import com.onehumanawa.cfhcore.content.quest.QuestBook.Chapter;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;

/** One atomic revision. Indexes refer to the approved source book for moves, and to the final book for writes. */
public record QuestPatch(List<Move> moves, List<String> remove, List<Write> writes, List<Chapter> chapters) {
	public QuestPatch(List<Move> moves, List<String> remove, List<Write> writes) {
		this(moves, remove, writes, null);
	}

	// Leave space for scope, revision, action and framing in a 32 KiB serverbound payload.
	public static final int LIMIT = 30000;

	public record Move(int at, int x, int y) {}

	public record Write(int at, Quest quest) {}

	public QuestPatch {
		moves = List.copyOf(moves);
		remove = List.copyOf(remove);
		writes = List.copyOf(writes);
		if (chapters != null) {
			chapters = List.copyOf(chapters);
		}
		int count = moves.size() + remove.size() + writes.size();
		QuestBook.require((count > 0 || chapters != null) && count <= 512, "size");
	}

	/** Keep the original book order even when an undo reinserts several deleted nodes. */
	public static QuestPatch between(QuestBook before, QuestBook after) {
		var moves = new ArrayList<Move>();
		var remove = new ArrayList<String>();
		var writes = new ArrayList<Write>();
		var source = before.quests();
		for (int i = 0; i < source.size(); i++) {
			Quest old = source.get(i);
			Quest next = after.get(old.id());
			if (next == null) {
				remove.add(old.id());
			} else if (!old.equals(next) && old.move(next.x(), next.y()).equals(next)) {
				moves.add(new Move(i, next.x(), next.y()));
			}
		}
		int index = 0;
		for (Quest next : after.quests()) {
			Quest old = before.get(next.id());
			if (old == null || !old.move(next.x(), next.y()).equals(next)) {
				writes.add(new Write(index, next));
			}
			index++;
		}
		return new QuestPatch(moves, remove, writes,
			before.chapters().equals(after.chapters()) ? null : after.chapters());
	}

	public String encode() {
		String value = QuestBook.JSON.toJson(this);
		QuestBook.require(value.getBytes(StandardCharsets.UTF_8).length <= LIMIT, "batch");
		return value;
	}

	/** Only validate the complete result. Intermediate states of a move may occupy another moving node's cell. */
	public QuestBook apply(QuestBook source) {
		var quests = new ArrayList<>(source.quests());
		var changed = new HashSet<String>();
		for (Move move : moves) {
			QuestBook.require(move.at >= 0 && move.at < quests.size(), "fields");
			Quest quest = quests.get(move.at);
			QuestBook.require(changed.add(quest.id()), "duplicate");
			quests.set(move.at, quest.move(move.x, move.y));
		}
		for (String id : remove) {
			QuestBook.require(changed.add(id) && source.get(id) != null, "missing");
		}
		var deleted = new HashSet<>(remove);
		quests.removeIf(q -> deleted.contains(q.id()));
		int previous = -1;
		for (Write write : writes) {
			Quest quest = write.quest;
			QuestBook.require(write.at > previous && write.at <= quests.size() && changed.add(quest.id()), "fields");
			if (source.get(quest.id()) == null) {
				quests.add(write.at, quest);
			} else {
				QuestBook.require(write.at < quests.size() && quests.get(write.at).id().equals(quest.id()), "id");
				quests.set(write.at, quest);
			}
			previous = write.at;
		}
		QuestBook result = source.withQuests(quests);
		return chapters == null ? result : result.withChapters(chapters);
	}
}
