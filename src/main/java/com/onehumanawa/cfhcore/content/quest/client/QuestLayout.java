package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

import com.onehumanawa.cfhcore.content.quest.QuestBook;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;

/** Pure grid operations against one immutable book snapshot. No global client state or network side effects. */
final class QuestLayout {
	private QuestLayout() {}

	private record Cell(int x, int y) {}

	static QuestBook move(QuestBook book, Set<String> selection, int dx, int dy) {
		return transform(book, selection, q -> q.move(q.x() + dx, q.y() + dy));
	}

	static QuestBook dependencies(QuestBook book, Set<String> children, Set<String> parents, boolean add) {
		return transform(book, children, quest -> {
			var links = new LinkedHashSet<>(quest.requires());
			if (add) {
				links.addAll(parents);
			} else {
				links.removeAll(parents);
			}
			return quest.link(List.copyOf(links));
		});
	}

	static QuestBook delete(QuestBook book, Set<String> selection) {
		// The graph validator rejects dangling prerequisites, so no external edge can be silently severed.
		return book.withQuests(book.quests().stream().filter(q -> !selection.contains(q.id())).toList());
	}

	static QuestBook transform(QuestBook book, Set<String> selection, UnaryOperator<Quest> action) {
		return book.withQuests(book.quests().stream()
			.map(q -> selection.contains(q.id()) ? action.apply(q) : q).toList());
	}

	/** A copy gets new IDs and internal edges. Existing external prerequisites remain shared. */
	static QuestBook paste(QuestBook book, List<Quest> copied, String chapter, int x, int y) {
		QuestBook.require(!copied.isEmpty(), "clipboard");
		QuestBook.require(copied.size() + book.quests().size() <= 512, "size");
		var cells = new HashSet<Cell>();
		for (var q : book.quests()) {
			if (q.chapter().equals(chapter)) {
				cells.add(new Cell(q.x(), q.y()));
			}
		}
		var ids = new HashMap<String, String>();
		for (var q : copied) {
			ids.put(q.id(), UUID.randomUUID().toString());
		}
		int dx = x - copied.stream().mapToInt(Quest::x).min().orElseThrow();
		int dy = y - copied.stream().mapToInt(Quest::y).min().orElseThrow();
		// Walk outward by Manhattan distance. Move the whole pattern, never individual nodes.
		for (int r = 0; r <= 32; r++) {
			for (int i = -r; i <= r; i++) {
				int d = r - Math.abs(i);
				for (int j = -d; j <= d; j += Math.max(1, 2 * d)) {
					int tx = dx + i, ty = dy + j;
					if (copied.stream().anyMatch(q -> Math.abs(q.x() + tx) > 1000 || Math.abs(q.y() + ty) > 1000
							|| cells.contains(new Cell(q.x() + tx, q.y() + ty)))) {
						continue;
					}
					var result = new ArrayList<>(book.quests());
					for (Quest q : copied) {
						var parents = q.requires().stream().map(id -> ids.getOrDefault(id, id)).toList();
						result.add(new Quest(ids.get(q.id()), chapter, q.title(), q.description(), q.icon(),
							q.x() + tx, q.y() + ty, parents, q.goals(), q.rewards(), q.xp(), q.frame()));
					}
					return book.withQuests(result);
				}
			}
		}
		throw new IllegalArgumentException("occupied");
	}

	/** Layer the selected DAG from left to right, retaining the vertical order of siblings. */
	static QuestBook arrange(QuestBook book, Set<String> selection) {
		var levels = new HashMap<String, Integer>();
		var lanes = new HashMap<Integer, Integer>();
		var layout = new HashMap<String, Quest>();
		var nodes = book.quests().stream().filter(q -> selection.contains(q.id()))
			.sorted(Comparator.comparingInt(Quest::y).thenComparingInt(Quest::x)).toList();
		QuestBook.require(!nodes.isEmpty(), "selection");
		int x = nodes.stream().mapToInt(Quest::x).min().orElseThrow();
		int y = nodes.getFirst().y();
		for (Quest q : nodes) {
			int column = depth(book, q, selection, levels);
			int row = lanes.merge(column, 1, Integer::sum) - 1;
			layout.put(q.id(), q.move(x + column, y + row));
		}
		return transform(book, selection, q -> layout.get(q.id()));
	}

	private static int depth(QuestBook book, Quest q, Set<String> selection, Map<String, Integer> levels) {
		Integer known = levels.get(q.id());
		if (known != null) {
			return known;
		}
		int level = 0;
		for (String id : q.requires()) {
			if (selection.contains(id)) {
				level = Math.max(level, 1 + depth(book, book.get(id), selection, levels));
			}
		}
		levels.put(q.id(), level);
		return level;
	}
}
