package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayDeque;
import java.util.Deque;

import com.onehumanawa.cfhcore.content.quest.QuestBook;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;
import com.onehumanawa.cfhcore.content.quest.QuestPatch;

/** Local history of acknowledged server edits. Foreign revisions invalidate both stacks. */
final class QuestHistory {
	private record Change(QuestPatch before, QuestPatch after) {}

	private final Deque<Change> undo = new ArrayDeque<>();
	private final Deque<Change> redo = new ArrayDeque<>();
	private String revision = QuestClient.revision;
	private Change sent;
	private String expected;
	private int direction;
	private long deadline;

	boolean busy() {
		if (sent != null && System.currentTimeMillis() > deadline) {
			sent = null;
		}
		return sent != null;
	}

	void reconcile() {
		if (!revision.equals(QuestClient.revision)) {
			undo.clear();
			redo.clear();
			sent = null;
			revision = QuestClient.revision;
		}
	}

	void edit(String id, Quest replacement) {
		edit(QuestClient.book.change(id, replacement));
	}

	void edit(QuestBook next) {
		reconcile();
		QuestBook book = QuestClient.book;
		QuestBook.require(!book.json().equals(next.json()), "unchanged");
		var change = new Change(QuestPatch.between(next, book), QuestPatch.between(book, next));
		// A delete must be reversible within the same bounded protocol as the original request.
		change.before.encode();
		send(change, 0);
	}

	void travel(boolean forward) {
		reconcile();
		var next = (forward ? redo : undo).peek();
		QuestBook.require(next != null, "history");
		send(next, forward ? 1 : -1);
	}

	private void send(Change change, int step) {
		QuestBook.require(!busy(), "busy");
		QuestPatch patch = step < 0 ? change.before : change.after;
		String value = patch.encode();
		expected = patch.apply(QuestClient.book).json();
		sent = change;
		direction = step;
		deadline = System.currentTimeMillis() + 10000;
		QuestClient.send("patch", "", value);
	}

	void reject() {
		sent = null;
	}

	void acknowledge() {
		if (sent == null || !QuestClient.book.json().equals(expected)) {
			reconcile();
			return;
		}
		revision = QuestClient.revision;
		if (direction < 0) {
			redo.push(undo.pop());
		} else {
			if (direction > 0) {
				redo.pop();
			} else {
				redo.clear();
			}
			undo.push(sent);
			if (undo.size() > 48) {
				undo.removeLast();
			}
		}
		sent = null;
	}
}
