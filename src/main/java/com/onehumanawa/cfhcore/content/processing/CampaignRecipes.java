package com.onehumanawa.cfhcore.content.processing;

import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.resources.ResourceLocation;

/** Filter prepared JSON before decoding. Create byproducts can be removed without losing the primary product. */
public final class CampaignRecipes {
	private CampaignRecipes() {}

	/** Keep source iteration order. As in the original reload hook, surviving recipe objects are edited in place. */
	public static Map<ResourceLocation, JsonElement> filter(Map<ResourceLocation, JsonElement> source) {
		Map<ResourceLocation, JsonElement> recipes = LinkedHashMap.newLinkedHashMap(source.size());
		source.forEach((id, json) -> {
			if (!discard(json)) {
				recipes.put(id, json);
			}
		});
		return recipes;
	}

	public static boolean discard(JsonElement json) {
		if (!json.isJsonObject()) {
			return false;
		}
		var recipe = json.getAsJsonObject();
		var typeField = recipe.get("type");
		String type = typeField != null && typeField.isJsonPrimitive() ? typeField.getAsString() : "";
		if (type.startsWith("minecraft:smithing_") || type.equals("create:haunting")) {
			return true;
		}
		var results = recipe.get("results");
		if (type.startsWith("create:") && results instanceof JsonArray outputs) {
			var entries = outputs.iterator();
			if (entries.hasNext() && forbidden(entries.next())) {
				return true;
			}
			while (entries.hasNext()) {
				if (forbidden(entries.next())) {
					entries.remove();
				}
			}
			return forbiddenFields(recipe, outputs);
		}
		return forbiddenFields(recipe, null);
	}

	private static boolean forbidden(JsonElement value) {
		if (value instanceof JsonObject object) {
			return forbiddenFields(object, null);
		}
		if (value instanceof JsonArray array) {
			for (var entry : array) {
				if (forbidden(entry)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean forbiddenFields(JsonObject object, JsonArray checkedOutputs) {
		for (var field : object.entrySet()) {
			var child = field.getValue();
			if (child == checkedOutputs) {
				continue;
			}
			if (child.isJsonPrimitive()) {
				switch (field.getKey()) {
					case "item", "id", "result", "ingredient", "tag" -> {
						if (RetiredItems.blocked(ResourceLocation.tryParse(child.getAsString()))) {
							return true;
						}
					}
				}
			} else if (forbidden(child)) {
				return true;
			}
		}
		return false;
	}
}
