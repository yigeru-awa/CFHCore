package com.onehumanawa.cfhcore.content.processing;

import java.util.Iterator;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.resources.ResourceLocation;

/** Remove obsolete production paths before recipe decoding, retaining usable secondary ore outputs. */
public final class CampaignRecipes {
	private CampaignRecipes() {}

	public static boolean discard(JsonElement json) {
		if (!json.isJsonObject()) {
			return false;
		}
		var recipe = json.getAsJsonObject();
		String type = text(recipe, "type");
		if (type.startsWith("minecraft:smithing_") || type.equals("create:haunting")) {
			return true;
		}
		if (type.startsWith("create:") && recipe.has("results") && recipe.get("results").isJsonArray()) {
			var outputs = recipe.getAsJsonArray("results");
			if (!outputs.isEmpty() && forbidden(outputs.get(0))) {
				return true;
			}
			Iterator<JsonElement> entries = outputs.iterator();
			while (entries.hasNext()) {
				if (forbidden(entries.next())) {
					entries.remove();
				}
			}
		}
		return forbidden(recipe);
	}

	private static String text(JsonObject object, String field) {
		return object.has(field) && object.get(field).isJsonPrimitive() ? object.get(field).getAsString() : "";
	}

	private static boolean forbidden(JsonElement value) {
		if (value.isJsonArray()) {
			for (var entry : value.getAsJsonArray()) {
				if (forbidden(entry)) {
					return true;
				}
			}
		} else if (value.isJsonObject()) {
			for (var field : value.getAsJsonObject().entrySet()) {
				var child = field.getValue();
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
		}
		return false;
	}
}
