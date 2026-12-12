package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.ArrayDeque;
import java.util.Deque;

import com.google.gson.JsonObject;

import net.minecraft.resources.ResourceLocation;

/** A single visual operation, import or template switch is one undo step. Server writes are never replayed. */
final class DraftHistory {
	private static final int LIMIT = 32;
	private final Deque<State> past = new ArrayDeque<>();
	private final Deque<State> future = new ArrayDeque<>();

	record State(ResourceLocation type, JsonObject json, int selection, String path) {
		State {
			json = json.deepCopy();
		}
	}

	boolean canUndo() {
		return !past.isEmpty();
	}

	boolean canRedo() {
		return !future.isEmpty();
	}

	void push(State before) {
		if (past.size() == LIMIT) {
			past.removeFirst();
		}
		past.addLast(before);
		future.clear();
	}

	State undo(State current) {
		future.addLast(current);
		return past.removeLast();
	}

	State redo(State current) {
		past.addLast(current);
		return future.removeLast();
	}
}
