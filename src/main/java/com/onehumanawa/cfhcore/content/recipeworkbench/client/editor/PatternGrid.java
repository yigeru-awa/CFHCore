package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.Arrays;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Square editing surface. Edits split shared symbols without rewriting other ingredients or their metadata. */
final class PatternGrid {
	private final JsonObject json;
	private final JsonObject key;
	private final int size;

	private PatternGrid(JsonObject json, int size) {
		this.json = json;
		this.key = json.getAsJsonObject("key");
		this.size = size;
	}

	static PatternGrid read(JsonObject json, String serializer) {
		int limit = switch (serializer) {
			case "minecraft:crafting_shaped" -> 3;
			case "create:mechanical_crafting" -> 9;
			default -> 0;
		};
		if (!(json.get("pattern") instanceof JsonArray pattern) || !(json.get("key") instanceof JsonObject)
				|| pattern.isEmpty() || pattern.size() > limit) {
			return null;
		}
		int size = Math.max(3, pattern.size());
		for (JsonElement row : pattern) {
			String line = RecipeDraft.text(row);
			if (line == null || line.length() > limit) {
				return null;
			}
			size = Math.max(size, line.length());
		}
		return new PatternGrid(json, size);
	}

	int size() {
		return size;
	}

	private char symbol(int cell) {
		JsonArray rows = json.getAsJsonArray("pattern");
		int row = cell / size;
		String line = row < rows.size() ? rows.get(row).getAsString() : "";
		return cell % size < line.length() ? line.charAt(cell % size) : ' ';
	}

	RecipeDraft.Field field(int cell) {
		char symbol = symbol(cell);
		String label = (cell % size + 1) + ", " + (cell / size + 1);
		JsonElement value = key.get(String.valueOf(symbol));
		String item = null;
		if (value instanceof JsonObject object && object.size() == 1 && symbol != ' ') {
			item = RecipeDraft.text(object.get("item"));
			String tag = RecipeDraft.text(object.get("tag"));
			if (tag != null) {
				item = "#" + tag;
			}
		}
		return RecipeDraft.Field.cell(label, cell, item, symbol != ' ' && item == null);
	}

	boolean put(int cell, String value) {
		char old = symbol(cell);
		char next = ' ';
		if (!value.isEmpty()) {
			JsonObject entry = new JsonObject();
			boolean tag = value.startsWith("#");
			entry.addProperty(tag ? "tag" : "item", tag ? value.substring(1) : value);
			if (entry.equals(key.get(String.valueOf(old)))) {
				return false;
			}
			for (var existing : key.entrySet()) {
				String name = existing.getKey();
				if (name.length() == 1 && !name.equals(" ") && entry.equals(existing.getValue())) {
					next = name.charAt(0);
					break;
				}
			}
			if (next == ' ') {
				// A 9x9 crafter may need more than 26 unique symbols.
				for (int i = 0; i < 94; i++) {
					char candidate = (char) ('!' + (32 + i) % 94);
					if (!key.has(String.valueOf(candidate))) {
						next = candidate;
						break;
					}
				}
				if (next == ' ') {
					return false;
				}
				key.add(String.valueOf(next), entry);
			}
		}
		if (old == next) {
			return false;
		}
		char[] cells = cells();
		cells[cell] = next;
		write(cells, size);
		if (old != ' ' && new String(cells).indexOf(old) < 0) {
			key.remove(String.valueOf(old));
		}
		return true;
	}

	private char[] cells() {
		char[] cells = new char[size * size];
		for (int i = 0; i < cells.length; i++) {
			cells[i] = symbol(i);
		}
		return cells;
	}

	private void write(char[] cells, int side) {
		JsonArray rows = new JsonArray(side);
		for (int i = 0; i < cells.length; i += side) {
			rows.add(new String(cells, i, side));
		}
		json.add("pattern", rows);
	}

	void transform(boolean rotate) {
		char[] result = new char[size * size];
		for (int i = 0; i < result.length; i++) {
			int row = i / size;
			int col = i % size;
			int target = rotate ? col * size + size - row - 1 : row * size + size - col - 1;
			result[target] = symbol(i);
		}
		write(result, size);
	}

	boolean resize(int side) {
		if (side < 3 || side > 9 || side == size) {
			return false;
		}
		char[] result = new char[side * side];
		Arrays.fill(result, ' ');
		for (int i = 0; i < size * size; i++) {
			int row = i / size;
			int col = i % size;
			if (row < side && col < side) {
				result[row * side + col] = symbol(i);
			} else if (symbol(i) != ' ') {
				return false;
			}
		}
		write(result, side);
		return true;
	}
}
