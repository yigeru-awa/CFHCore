package com.onehumanawa.cfhcore.content.processing;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.resources.ResourceLocation;

public final class CampaignRegression {
	private CampaignRegression() {}

	public static void main(String[] args) throws IOException {
		checkArchive();
		checkResultFiltering();
		for (String path : List.of("spire_armor_trim_smithing_template", "netherite_upgrade_smithing_template",
				"ender_pearl", "enchanted_book", "totem_of_undying", "purple_shulker_box")) {
			if (!RetiredItems.blocked(ResourceLocation.withDefaultNamespace(path))) {
				throw new AssertionError(path);
			}
		}
		for (String path : List.of("quartz", "golden_apple", "redstone", "obsidian", "pulse_extender")) {
			if (RetiredItems.blocked(ResourceLocation.withDefaultNamespace(path))) {
				throw new AssertionError(path);
			}
		}
		var ore = JsonParser.parseString("""
			{"type":"create:crushing","results":[{"id":"create:crushed_raw_iron"},{"id":"create:experience_nugget"}]}
			""").getAsJsonObject();
		if (CampaignRecipes.discard(ore) || ore.getAsJsonArray("results").size() != 1
				|| !CampaignRecipes.discard(JsonParser.parseString("""
					{"type":"minecraft:crafting_shaped","key":{"A":{"item":"minecraft:ender_pearl"}}}
					"""))) {
			throw new AssertionError("Recipe filtering changed");
		}
	}

	private static void checkResultFiltering() {
		var first = ResourceLocation.parse("test:first");
		var removed = ResourceLocation.parse("test:removed");
		var last = ResourceLocation.parse("test:last");
		var source = new LinkedHashMap<ResourceLocation, JsonElement>();
		source.put(first, JsonParser.parseString("""
			{"type":"create:crushing","results":[{"id":"minecraft:iron_ingot"},{"id":"create:experience_nugget"},
			{"id":"minecraft:enchanted_book"},{"id":"minecraft:gold_ingot","chance":0.25}]}
			"""));
		source.put(removed, JsonParser.parseString("""
			{"type":"create:crushing","results":[{"id":"minecraft:ender_pearl"},{"id":"minecraft:quartz"}]}
			"""));
		source.put(last, JsonParser.parseString("""
			{"type":"create:milling","results":[]}
			"""));
		var filtered = CampaignRecipes.filter(source);
		if (!List.copyOf(filtered.keySet()).equals(List.of(first, last)) || !source.containsKey(removed)) {
			throw new AssertionError("Recipe filtering changed the source keys, iteration order or primary result rule");
		}
		var expected = JsonParser.parseString("""
			[{"id":"minecraft:iron_ingot"},{"id":"minecraft:gold_ingot","chance":0.25}]
			""");
		if (!expected.equals(filtered.get(first).getAsJsonObject().get("results"))) {
			throw new AssertionError("Byproduct removal changed a surviving output or skipped an adjacent exclusion");
		}
		if (!CampaignRecipes.discard(JsonParser.parseString("""
				{"type":"create:milling","results":[{"id":"minecraft:gold_ingot"}],"ingredients":[{"tag":"c:ores/netherite"}]}
				"""))) {
			throw new AssertionError("Checking Create outputs skipped the banned ingredient");
		}
	}

	/** The archive must consume the four distinct drives that the analyzer actually produces. */
	private static void checkArchive() throws IOException {
		var archive = precisionRecipe("reference_archive");
		if (!archive.has("accept_mirrored") || !archive.get("accept_mirrored").isJsonPrimitive()
				|| !archive.getAsJsonPrimitive("accept_mirrored").isBoolean()) {
			throw new AssertionError("Create requires accept_mirrored on mechanical crafting recipes");
		}
		Set<String> required = new HashSet<>();
		var key = archive.getAsJsonObject("key");
		for (var row : archive.getAsJsonArray("pattern")) {
			for (char slot : row.getAsString().toCharArray()) {
				var input = key.getAsJsonObject(String.valueOf(slot));
				if (input != null && input.has("items") && input.get("items").getAsString().equals("cfhcore:reference_disk")) {
					String metal = input.getAsJsonObject("components").get("cfhcore:reference_metal").getAsString();
					if (!required.add(metal)) {
						throw new AssertionError("Repeated drive in reference archive: " + metal);
					}
				}
			}
		}
		if (!required.equals(Set.of("iron", "copper", "brass", "gold"))) {
			throw new AssertionError("Incomplete drive set: " + required);
		}
		for (String metal : required) {
			var recipe = precisionRecipe(metal + "_reference_disk");
			var disk = recipe.getAsJsonObject("result");
			if (!recipe.get("type").getAsString().equals("cfhcore:differential_analysis")
					|| !recipe.getAsJsonObject("ingredient").get("item").getAsString().equals("cfhcore:" + metal + "_pair")
					|| !disk.get("id").getAsString().equals("cfhcore:reference_disk")
					|| !disk.getAsJsonObject("components").get("cfhcore:reference_metal").getAsString().equals(metal)) {
				throw new AssertionError("Unusable analyzer output for " + metal);
			}
		}
	}

	private static JsonObject precisionRecipe(String id) throws IOException {
		String path = "/data/cfhcore/recipe/precision/" + id + ".json";
		try (var input = CampaignRegression.class.getResourceAsStream(path)) {
			if (input == null) {
				throw new AssertionError("Missing recipe " + path);
			}
			var recipe = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
			if (CampaignRecipes.discard(recipe)) {
				throw new AssertionError("Campaign filter removed " + path);
			}
			return recipe;
		}
	}
}
