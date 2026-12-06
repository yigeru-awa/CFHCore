package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import net.minecraft.resources.ResourceLocation;

/** Mutable JSON draft. Edits replace one recognized leaf or one vanilla grid cell, never a whole mod object. */
final class RecipeDraft {
	private static final Set<String> INPUTS = Set.of("ingredient", "ingredients", "input", "inputs", "item_input",
		"item_inputs", "input_items", "base", "addition", "template", "catalyst");
	private static final Set<String> OUTPUTS = Set.of("result", "results", "output", "outputs", "item_output",
		"item_outputs", "output_items", "product", "products");
	private static final int MAX_FIELDS = 512;
	private final JsonObject json;
	private final boolean vanillaGrid;

	RecipeDraft(JsonObject json) {
		this.json = json.deepCopy();
		this.vanillaGrid = "minecraft:crafting_shaped".equals(text(json.get("type"))) && hasVanillaGrid(json);
	}

	JsonObject json() {
		return this.json;
	}

	boolean vanillaGrid() {
		return this.vanillaGrid;
	}

	List<Field> fields() {
		List<Field> result = new ArrayList<>();
		if (this.vanillaGrid) {
			JsonArray pattern = this.json.getAsJsonArray("pattern");
			JsonObject key = this.json.getAsJsonObject("key");
			for (int cell = 0; cell < 9; cell++) {
				char symbol = this.symbolAt(cell);
				JsonElement ingredient = key.get(String.valueOf(symbol));
				String label = "pattern[" + (cell / 3 + 1) + "," + (cell % 3 + 1) + "]";
				if (symbol == ' ') {
					result.add(new Field(List.of(), label, Role.INPUT, cell, null, false));
				} else if (vanillaIngredient(ingredient)) {
					result.add(new Field(List.of(), label, Role.INPUT, cell, ingredientId(ingredient), false));
				} else {
					result.add(new Field(List.of(), label, Role.INPUT, cell, null, true));
				}
			}
		}
		for (Map.Entry<String, JsonElement> entry : this.json.entrySet()) {
			String name = entry.getKey();
			if (INPUTS.contains(name) || (!this.vanillaGrid && name.equals("key"))) {
				scan(entry.getValue(), List.of(name), Role.INPUT, result, 0);
			} else if (OUTPUTS.contains(name)) {
				scan(entry.getValue(), List.of(name), Role.OUTPUT, result, 0);
			}
		}
		return List.copyOf(result);
	}

	boolean put(Field field, ResourceLocation id) {
		if (field.readOnly()) {
			return false;
		}
		if (field.cell() >= 0) {
			return this.putCell(field.cell(), id);
		}
		String replacement = id == null ? "" : id.toString();
		List<Object> path = field.path();
		JsonElement parent = this.json;
		for (Object part : path.subList(0, path.size() - 1)) {
			parent = part instanceof Integer index ? parent.getAsJsonArray().get(index)
				: parent.getAsJsonObject().get((String) part);
		}
		Object part = path.getLast();
		if (part instanceof Integer index) {
			parent.getAsJsonArray().set(index, new JsonPrimitive(replacement));
		} else {
			parent.getAsJsonObject().addProperty((String) part, replacement);
		}
		return true;
	}

	private boolean putCell(int cell, ResourceLocation id) {
		char current = this.symbolAt(cell);
		if (current == ' ' && id == null) {
			return false;
		}
		JsonObject key = this.json.getAsJsonObject("key");
		char replacement = ' ';
		if (id != null) {
			if (current != ' ' && id.toString().equals(ingredientId(key.get(String.valueOf(current))))) {
				return true;
			}
			for (char candidate = 'A'; candidate <= 'Z'; candidate++) {
				if (!key.has(String.valueOf(candidate))) {
					replacement = candidate;
					break;
				}
			}
			if (replacement == ' ') {
				return false;
			}
			JsonObject item = new JsonObject();
			item.addProperty("item", id.toString());
			key.add(String.valueOf(replacement), item);
		}
		// Expand to the actual 3x3 editing grid; the vanilla codec trims unused outside rows and columns.
		char[][] grid = new char[3][3];
		for (int i = 0; i < 9; i++) {
			grid[i / 3][i % 3] = i == cell ? replacement : this.symbolAt(i);
		}
		JsonArray pattern = new JsonArray(3);
		boolean keepCurrent = false;
		for (char[] row : grid) {
			String line = new String(row);
			pattern.add(line);
			keepCurrent |= line.indexOf(current) >= 0;
		}
		if (current != ' ' && !keepCurrent) {
			key.remove(String.valueOf(current));
		}
		this.json.add("pattern", pattern);
		return true;
	}

	private char symbolAt(int cell) {
		JsonArray pattern = this.json.getAsJsonArray("pattern");
		int row = cell / 3;
		int column = cell % 3;
		String line = row < pattern.size() ? pattern.get(row).getAsString() : "";
		return column < line.length() ? line.charAt(column) : ' ';
	}

	private static void scan(JsonElement element, List<Object> path, Role role, List<Field> fields, int depth) {
		if (depth > 8 || fields.size() >= MAX_FIELDS) {
			return;
		}
		if (element.isJsonArray()) {
			JsonArray array = element.getAsJsonArray();
			for (int i = 0; i < array.size() && fields.size() < MAX_FIELDS; i++) {
				scan(array.get(i), append(path, i), role, fields, depth + 1);
			}
			return;
		}
		if (element.isJsonObject()) {
			JsonObject object = element.getAsJsonObject();
			if (object.has("fluid") || object.has("fluid_tag") || object.has("type")) {
				return;
			}
			for (String leaf : List.of("item", "id")) {
				String value = text(object.get(leaf));
				if (validId(value) || "".equals(value)) {
					List<Object> leafPath = append(path, leaf);
					fields.add(new Field(leafPath, label(leafPath), role, -1, value.isEmpty() ? null : value, false));
					return;
				}
			}
			for (Map.Entry<String, JsonElement> child : object.entrySet()) {
				if ((path.size() == 1 && path.getFirst().equals("key")) || INPUTS.contains(child.getKey())
						|| OUTPUTS.contains(child.getKey()) || child.getKey().equals("stack")) {
					scan(child.getValue(), append(path, child.getKey()), role, fields, depth + 1);
				}
			}
		} else {
			String value = text(element);
			if (validId(value) || "".equals(value)) {
				fields.add(new Field(path, label(path), role, -1, value.isEmpty() ? null : value, false));
			}
		}
	}

	private static boolean hasVanillaGrid(JsonObject object) {
		if (!(object.get("pattern") instanceof JsonArray pattern)
				|| !(object.get("key") instanceof JsonObject) || pattern.isEmpty() || pattern.size() > 3) {
			return false;
		}
		for (JsonElement row : pattern) {
			String text = text(row);
			if (text == null || text.length() > 3) {
				return false;
			}
		}
		return true;
	}

	private static boolean vanillaIngredient(JsonElement element) {
		return element instanceof JsonObject object && object.size() == 1 && ingredientId(object) != null;
	}

	private static String ingredientId(JsonElement element) {
		if (!(element instanceof JsonObject object)) {
			return null;
		}
		String item = text(object.get("item"));
		String tag = text(object.get("tag"));
		return validId(item) ? item : validId(tag) ? "#" + tag : null;
	}

	private static String text(JsonElement value) {
		return value instanceof JsonPrimitive primitive && primitive.isString() ? primitive.getAsString() : null;
	}

	private static boolean validId(String value) {
		return value != null && !value.isEmpty() && ResourceLocation.tryParse(value) != null;
	}

	private static List<Object> append(List<Object> path, Object part) {
		List<Object> result = new ArrayList<>(path);
		result.add(part);
		return List.copyOf(result);
	}

	private static String label(List<Object> path) {
		StringBuilder result = new StringBuilder();
		for (Object part : path) {
			if (part instanceof Integer index) {
				result.append('[').append(index).append(']');
			} else {
				if (!result.isEmpty()) {
					result.append('.');
				}
				result.append(part);
			}
		}
		return result.toString();
	}

	enum Role {
		INPUT, OUTPUT
	}

	record Field(List<Object> path, String label, Role role, int cell, String item, boolean readOnly) {
	}
}
