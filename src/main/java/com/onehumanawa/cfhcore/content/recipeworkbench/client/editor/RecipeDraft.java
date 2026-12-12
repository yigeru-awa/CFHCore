package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import net.minecraft.resources.ResourceLocation;

/** Client-thread working copy. Fields refer to the current tree and are rebuilt after every transaction. */
final class RecipeDraft {
	private static final Set<String> INPUTS = Set.of("ingredient", "ingredients", "input", "inputs", "item_input",
		"item_inputs", "input_items", "base", "addition", "template", "catalyst", "tool");
	private static final Set<String> OUTPUTS = Set.of("result", "results", "output", "outputs", "item_output",
		"item_outputs", "output_items", "product", "products");
	private static final int MAX_FIELDS = 512;
	private final JsonObject json;
	private final String serializer;
	private PatternGrid grid;

	RecipeDraft(JsonObject json) {
		this.json = json.deepCopy();
		this.serializer = ResourceLocation.parse(json.get("type").getAsString()).toString();
		this.grid = PatternGrid.read(this.json, serializer);
	}

	JsonObject json() {
		return json;
	}

	String serializer() {
		return serializer;
	}

	boolean vanillaGrid() {
		return grid != null && serializer.equals("minecraft:crafting_shaped");
	}

	int side() {
		return grid == null ? 0 : grid.size();
	}

	void transform(boolean rotate) {
		grid.transform(rotate);
	}

	boolean resize(int side) {
		if (grid == null || vanillaGrid() || !grid.resize(side)) {
			return false;
		}
		grid = PatternGrid.read(json, serializer);
		return true;
	}

	List<Field> fields() {
		List<Field> result = new ArrayList<>();
		for (int cell = 0; cell < side() * side(); cell++) {
			result.add(grid.field(cell));
		}
		for (var entry : json.entrySet()) {
			String name = entry.getKey();
			if (name.equals("sequence") && AssemblySteps.supported(json)) {
				JsonArray steps = entry.getValue().getAsJsonArray();
				for (int i = 0; i < steps.size(); i++) {
					String machine = AssemblySteps.machine(steps.get(i));
					if (machine == null || !AssemblySteps.MACHINES.contains(machine)) {
						continue;
					}
					// First input and result are managed by the transitional item.
					if (steps.get(i).getAsJsonObject().get("ingredients") instanceof JsonArray items && items.size() > 1) {
						String label = (i + 1) + " / " + machine.substring("create:".length());
						scan(items, 1, label, Role.INPUT, result, 0, null, -1);
					}
				}
			} else if (INPUTS.contains(name) || (grid == null && name.equals("key"))
					|| (name.equals("transitional_item") && AssemblySteps.supported(json))) {
				scan(json, name, name, Role.INPUT, result, 0, null, -1);
			} else if (OUTPUTS.contains(name)) {
				scan(json, name, name, Role.OUTPUT, result, 0, null, -1);
			}
		}
		return List.copyOf(result);
	}

	boolean put(Field field, ResourceLocation id) {
		return assign(field, id == null ? "" : id.toString());
	}

	boolean assign(Field field, String value) {
		boolean tag = value.startsWith("#");
		String id = tag ? value.substring(1) : value;
		if (field.readOnly() || (tag && !field.canTag()) || (!value.isEmpty()
				&& (id.isEmpty() || ResourceLocation.tryParse(id) == null))) {
			return false;
		}
		if (field.cell() >= 0) {
			return grid.put(field.cell(), value);
		}
		if (field.parent() instanceof JsonObject object) {
			String key = (String) field.leaf();
			if (field.canTag() && !value.isEmpty()) {
				String next = tag ? "tag" : field.fluid() ? "fluid" : "item";
				if (!next.equals(key)) {
					object.remove(key);
					key = next;
					if (field.fluid()) {
						object.addProperty("type", tag ? "neoforge:tag" : "neoforge:single");
					}
				}
			}
			if (field.label().equals("transitional_item") && AssemblySteps.supported(json)) {
				String old = field.item() == null ? "" : field.item();
				json.getAsJsonArray("sequence").forEach(step -> AssemblySteps.relink(step, old, id));
			}
			object.addProperty(key, id);
		} else {
			field.parent().getAsJsonArray().set((int) field.leaf(), new JsonPrimitive(id));
		}
		return true;
	}

	boolean canAdd(Role role, boolean fluid) {
		String name = role.array();
		if (!(json.get(name) instanceof JsonArray array) || array.size() >= 128) {
			return false;
		}
		int limit = capacity(role, fluid);
		int count = 0;
		for (JsonElement slot : array) {
			boolean liquid = slot instanceof JsonObject object && object.has("amount");
			if (liquid == fluid) {
				count++;
			}
		}
		return count < limit;
	}

	// Match machine capacities before inserting placeholders. The codec still validates the complete draft.
	private int capacity(Role role, boolean fluid) {
		boolean input = role == Role.INPUT;
		if (fluid) {
			return switch (serializer) {
				case "create:mixing", "create:compacting", "create:basin" -> 2;
				case "create:filling" -> input ? 1 : 0;
				case "create:emptying" -> input ? 0 : 1;
				default -> 0;
			};
		}
		return switch (serializer) {
			case "minecraft:crafting_shapeless" -> input ? 9 : 0;
			case "farmersdelight:cooking" -> input ? 6 : 0;
			case "create:mixing", "create:compacting", "create:basin" -> input ? 64 : 4;
			case "create:cutting", "create:milling" -> input ? 1 : 4;
			case "create:deploying", "create:item_application" -> input ? 2 : 4;
			case "create:crushing" -> input ? 1 : 7;
			case "create:pressing" -> input ? 1 : 2;
			case "create:haunting", "create:splashing" -> input ? 1 : 12;
			case "create:emptying", "create:filling", "create:sandpaper_polishing" -> 1;
			case "create:sequenced_assembly" -> input ? 0 : 128;
			default -> 0;
		};
	}

	void add(Role role, boolean fluid) {
		if (!canAdd(role, fluid)) {
			return;
		}
		JsonObject slot = new JsonObject();
		if (fluid) {
			slot.addProperty("amount", 250);
			if (role == Role.INPUT) {
				slot.addProperty("type", "neoforge:single");
			}
		}
		slot.addProperty(role == Role.OUTPUT ? "id" : fluid ? "fluid" : "item", "");
		json.getAsJsonArray(role.array()).add(slot);
	}

	boolean changeList(Field field, Operation operation) {
		if (field.index() < 0) {
			return false;
		}
		if (operation == Operation.COPY && !canAdd(field.role(), field.fluid())) {
			return false;
		}
		return changeList(json.getAsJsonArray(field.role().array()), field.index(), operation);
	}

	static boolean changeList(JsonArray list, int index, Operation operation) {
		switch (operation) {
			case REMOVE -> list.remove(index);
			case COPY -> list.add(list.get(index).deepCopy());
			case EARLIER, LATER -> {
				int to = index + (operation == Operation.EARLIER ? -1 : 1);
				if (to < 0 || to >= list.size()) {
					return false;
				}
				list.set(index, list.set(to, list.get(index)));
			}
		}
		return true;
	}

	/** Only direct list elements can be removed or duplicated. Nested alternatives retain their original shape. */
	private void scan(JsonElement parent, Object leaf, String label, Role role, List<Field> fields,
			int depth, String list, int index) {
		if (depth > 8 || fields.size() >= MAX_FIELDS) {
			return;
		}
		JsonElement element = leaf instanceof Integer i ? parent.getAsJsonArray().get(i)
			: parent.getAsJsonObject().get((String) leaf);
		if (element instanceof JsonArray array) {
			boolean direct = depth == 0 && label.equals(role.array())
				&& (capacity(role, false) > 0 || capacity(role, true) > 0);
			for (int i = 0; i < array.size() && fields.size() < MAX_FIELDS; i++) {
				scan(array, i, label + "[" + i + "]", role, fields, depth + 1, direct ? label : null, direct ? i : -1);
			}
			return;
		}
		if (!(element instanceof JsonObject object)) {
			String id = text(element);
			if (isId(id)) {
				fields.add(new Field(parent, leaf, label, role, -1, id.isEmpty() ? null : id, false, false, false, index));
			}
			return;
		}
		boolean fluid = object.has("amount") && (object.has("fluid") || object.has("tag") || object.has("id"));
		if (object.has("type") && !(fluid && ("neoforge:single".equals(text(object.get("type")))
				|| "neoforge:tag".equals(text(object.get("type")))))) {
			if (list != null) {
				fields.add(new Field(object, "", label, role, -1, null, true, object.has("amount"), false, index));
			}
			return;
		}
		for (String key : List.of("item", "id", "tag", "fluid")) {
			String id = text(object.get(key));
			if (isId(id)) {
				boolean canTag = role == Role.INPUT && !key.equals("id")
					&& (fluid || object.size() == 1);
				String value = id.isEmpty() ? null : key.equals("tag") ? "#" + id : id;
				fields.add(new Field(object, key, label, role, -1, value, false, fluid, canTag, index));
				return;
			}
		}
		for (var child : object.entrySet()) {
			String name = child.getKey();
			if (label.equals("key") || INPUTS.contains(name) || OUTPUTS.contains(name)
					|| name.equals("stack") || name.equals("item")) {
				scan(object, name, label + "." + name, role, fields, depth + 1, null, -1);
			}
		}
	}

	static String text(JsonElement value) {
		return value instanceof JsonPrimitive primitive && primitive.isString() ? primitive.getAsString() : null;
	}

	private static boolean isId(String value) {
		return value != null && (value.isEmpty() || ResourceLocation.tryParse(value) != null);
	}

	enum Role {
		INPUT, OUTPUT;

		String array() {
			return this == INPUT ? "ingredients" : "results";
		}
	}

	enum Operation {
		COPY, REMOVE, EARLIER, LATER
	}

	record Field(JsonElement parent, Object leaf, String label, Role role, int cell, String item,
			boolean readOnly, boolean fluid, boolean canTag, int index) {
		static Field cell(String label, int cell, String item, boolean locked) {
			return new Field(null, null, label, Role.INPUT, cell, item, locked, false, true, -1);
		}

		String quantity() {
			if (readOnly || !(parent instanceof JsonObject object)) {
				return null;
			}
			if (fluid) {
				return "amount";
			}
			return role == Role.OUTPUT && (leaf.equals("id") || object.has("count")) ? "count" : null;
		}

		String number(String key, String fallback) {
			if (parent instanceof JsonObject object && object.get(key) instanceof JsonPrimitive number && number.isNumber()) {
				return number.getAsString();
			}
			return fallback;
		}

		void setNumber(String key, Number number) {
			parent.getAsJsonObject().addProperty(key, number);
		}
	}
}
