package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.resources.ResourceLocation;

/** Create uses the same transitional stack on both sides of each standard assembly step. */
final class AssemblySteps {
	static final List<String> MACHINES = List.of("create:deploying", "create:pressing", "create:cutting",
		"create:filling");

	private AssemblySteps() {
	}

	static boolean supported(JsonObject recipe) {
		return "create:sequenced_assembly".equals(RecipeDraft.text(recipe.get("type")))
			&& recipe.get("transitional_item") instanceof JsonObject
			&& recipe.get("sequence") instanceof JsonArray;
	}

	static String machine(JsonElement step) {
		return step instanceof JsonObject object ? RecipeDraft.text(object.get("type")) : null;
	}

	static void append(JsonObject recipe, String machine) {
		String transition = RecipeDraft.text(recipe.getAsJsonObject("transitional_item").get("id"));
		JsonObject step;
		if (machine.equals("create:deploying") || machine.equals("create:filling")) {
			step = RecipeDefinitions.blank(ResourceLocation.parse(machine));
		} else {
			step = new JsonObject();
			step.addProperty("type", machine);
			step.add("ingredients", stack("item"));
			step.add("results", stack("id"));
		}
		relink(step, "", transition == null ? "" : transition);
		recipe.getAsJsonArray("sequence").add(step);
	}

	private static JsonArray stack(String key) {
		JsonObject blank = new JsonObject();
		blank.addProperty(key, "");
		JsonArray array = new JsonArray();
		array.add(blank);
		return array;
	}

	static void relink(JsonElement step, String old, String replacement) {
		if (!(step instanceof JsonObject object) || machine(step) == null || !MACHINES.contains(machine(step))) {
			return;
		}
		replaceFirst(object.get("ingredients"), "item", old, replacement);
		replaceFirst(object.get("results"), "id", old, replacement);
	}

	private static void replaceFirst(JsonElement value, String key, String old, String replacement) {
		if (value instanceof JsonArray list && !list.isEmpty() && list.get(0) instanceof JsonObject stack
				&& old.equals(RecipeDraft.text(stack.get(key)))) {
			stack.addProperty(key, replacement);
		}
	}
}
