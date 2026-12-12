package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;

/** Registry definitions only. Neither this catalog nor the blank draft reads a world's recipe list. */
final class RecipeDefinitions {
	private RecipeDefinitions() {
	}

	static List<ResourceLocation> types() {
		return BuiltInRegistries.RECIPE_TYPE.keySet().stream().sorted().toList();
	}

	/** Known associations precede the complete serializer registry: mod serializers need not share a type's ID. */
	static List<ResourceLocation> serializers(ResourceLocation type) {
		var preferred = new LinkedHashSet<ResourceLocation>();
		if (type.getNamespace().equals("minecraft")) {
			switch (type.getPath()) {
				case "crafting" -> {
					preferred.add(vanilla("crafting_shaped"));
					preferred.add(vanilla("crafting_shapeless"));
				}
				case "smithing" -> {
					preferred.add(vanilla("smithing_transform"));
					preferred.add(vanilla("smithing_trim"));
				}
				default -> { }
			}
		}
		var recipeType = BuiltInRegistries.RECIPE_TYPE.get(type);
		for (AllRecipeTypes definition : AllRecipeTypes.values()) {
			if (definition.getType() == recipeType) {
				preferred.add(BuiltInRegistries.RECIPE_SERIALIZER.getKey(definition.getSerializer()));
			}
		}
		if (BuiltInRegistries.RECIPE_SERIALIZER.containsKey(type)) {
			preferred.add(type);
		}
		preferred.remove(null);
		var rest = new ArrayList<>(BuiltInRegistries.RECIPE_SERIALIZER.keySet());
		rest.sort(ResourceLocation::compareTo);
		preferred.addAll(rest);
		return List.copyOf(preferred);
	}

	static JsonObject blank(ResourceLocation serializer) {
		String shape = "{}";
		if (serializer.getNamespace().equals("minecraft")) {
			shape = switch (serializer.getPath()) {
				case "crafting_shaped" -> "{\"key\":{},\"pattern\":[\"   \",\"   \",\"   \"],\"result\":{\"id\":\"\"}}";
				case "crafting_shapeless" -> "{\"ingredients\":[{\"item\":\"\"}],\"result\":{\"id\":\"\"}}";
				case "smelting", "blasting", "smoking", "campfire_cooking", "stonecutting" ->
					"{\"ingredient\":{\"item\":\"\"},\"result\":{\"id\":\"\"}}";
				case "smithing_transform" ->
					"{\"template\":{\"item\":\"\"},\"base\":{\"item\":\"\"},\"addition\":{\"item\":\"\"},\"result\":{\"id\":\"\"}}";
				case "smithing_trim" -> "{\"template\":{\"item\":\"\"},\"base\":{\"item\":\"\"},\"addition\":{\"item\":\"\"}}";
				default -> "{}";
			};
		} else {
			shape = switch (serializer.toString()) {
				case "create:sequenced_assembly" -> """
					{"ingredient":{"item":""},"transitional_item":{"id":""},"sequence":[],"results":[{"id":""}],"loops":1}
					""";
				case "create:mechanical_crafting" -> """
					{"accept_mirrored":false,"key":{},"pattern":["     ","     ","     ","     ","     "],"result":{"id":""}}
					""";
				case "create:deploying", "create:item_application" -> """
					{"ingredients":[{"item":""},{"item":""}],"results":[{"id":""}]}
					""";
				case "create:filling" -> """
					{"ingredients":[{"item":""},{"type":"neoforge:single","amount":250,"fluid":""}],"results":[{"id":""}]}
					""";
				case "create:emptying" -> """
					{"ingredients":[{"item":""}],"results":[{"id":""},{"amount":250,"id":""}]}
					""";
				case "farmersdelight:cooking" -> """
					{"ingredients":[{"item":""}],"result":{"id":""}}
					""";
				case "farmersdelight:cutting" -> """
					{"ingredients":[{"item":""}],"tool":{"tag":"c:tools/knife"},"result":[{"item":{"id":""}}]}
					""";
				default -> BuiltInRegistries.RECIPE_SERIALIZER.get(serializer) instanceof StandardProcessingRecipe.Serializer<?>
					? "{\"ingredients\":[{\"item\":\"\"}],\"results\":[{\"id\":\"\"}]}" : "{}";
			};
		}
		JsonObject result = JsonParser.parseString(shape).getAsJsonObject();
		result.addProperty("type", serializer.toString());
		return result;
	}

	static Component label(ResourceLocation id) {
		String key = switch (id.getNamespace()) {
			case "create" -> "create.recipe." + switch (id.getPath()) {
				case "compacting" -> "packing";
				case "cutting" -> "sawing";
				case "splashing" -> "fan_washing";
				case "haunting" -> "fan_haunting";
				case "filling" -> "spout_filling";
				case "emptying" -> "draining";
				default -> id.getPath();
			};
			case "minecraft" -> "cfhcore.workbench.editor.kind." + id.getPath();
			default -> "";
		};
		return Language.getInstance().has(key) ? Component.translatable(key).append("  /  " + id)
			: Component.literal(id.toString());
	}

	static ResourceLocation typeFor(ResourceLocation serializer, ResourceLocation fallback) {
		return switch (serializer.toString()) {
			case "minecraft:crafting_shaped", "minecraft:crafting_shapeless" -> vanilla("crafting");
			case "minecraft:smithing_transform", "minecraft:smithing_trim" -> vanilla("smithing");
			default -> BuiltInRegistries.RECIPE_TYPE.containsKey(serializer) ? serializer : fallback;
		};
	}

	private static ResourceLocation vanilla(String path) {
		return ResourceLocation.withDefaultNamespace(path);
	}
}
