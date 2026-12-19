package com.onehumanawa.cfhcore.content.precision.analysis;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Follow each physical sample through the shipped recipes and its reference disk model. */
final class PrecisionAssetsRegression {
	private static final String COMPONENT = "cfhcore:reference_metal";
	private static final String DISK = "cfhcore:reference_disk";

	private PrecisionAssetsRegression() {}

	static void check() throws IOException {
		var film = recipe("sensitive_film", "cfhcore:exposure");
		require(item(film.getAsJsonObject("ingredient")).equals("cfhcore:coated_film"), "Missing film input");
		checkOutput(film.getAsJsonObject("result"), "cfhcore:sensitive_film");

		var archive = archiveMetals();
		var disk = json("/assets/cfhcore/models/item/reference_disk.json");
		var overrides = disk.getAsJsonArray("overrides");
		require(overrides.size() == Metal.values().length - 1, "Missing or duplicate disk models");
		for (var metal : Metal.values()) {
			String id = metal.getSerializedName();
			checkTrace(id + "_ingot_trace", metal.ingot);
			checkTrace(id + "_sheet_trace", metal.sheet);
			checkPair(id);
			require(archive.remove(id), "Missing archive input " + id);

			String model = "cfhcore:item/" + id + "_standard";
			if (metal.modelIndex() == 0) {
				require(disk.getAsJsonObject("textures").get("layer0").getAsString().equals(model), id);
			} else {
				var override = overrides.get(metal.modelIndex() - 1).getAsJsonObject();
				require(override.getAsJsonObject("predicate").get(COMPONENT).getAsInt() == metal.modelIndex()
					&& override.get("model").getAsString().equals(model), "Wrong disk model for " + id);
			}
		}
		require(archive.isEmpty(), "Unknown archive metals " + archive);
	}

	private static void checkTrace(String trace, String sample) throws IOException {
		var deploy = recipe(trace, "create:deploying");
		var inputs = deploy.getAsJsonArray("ingredients");
		require(item(inputs.get(0).getAsJsonObject()).equals("cfhcore:sensitive_film")
			&& item(inputs.get(1).getAsJsonObject()).equals(sample) && deploy.get("keep_held_item").getAsBoolean(),
			"Incorrect or destructive sample measurement for " + trace);
		checkOutput(deploy.getAsJsonArray("results").get(0).getAsJsonObject(), "cfhcore:" + trace);
	}

	private static void checkPair(String metal) throws IOException {
		String base = "cfhcore:" + metal;
		var pair = recipe(metal + "_pair", "create:mixing");
		var ingredients = new HashSet<String>();
		for (var ingredient : pair.getAsJsonArray("ingredients")) {
			ingredients.add(item(ingredient.getAsJsonObject()));
		}
		require(ingredients.containsAll(Set.of(base + "_ingot_trace", base + "_sheet_trace", "minecraft:redstone")),
			"Missing measurement or power for " + metal);
		checkOutput(pair.getAsJsonArray("results").get(0).getAsJsonObject(), base + "_pair");

		var analysis = recipe(metal + "_reference_disk", "cfhcore:differential_analysis");
		require(item(analysis.getAsJsonObject("ingredient")).equals(base + "_pair"), "Wrong pair for " + metal);
		var result = analysis.getAsJsonObject("result");
		checkOutput(result, DISK);
		require(result.getAsJsonObject("components").get(COMPONENT).getAsString().equals(metal), metal);
	}

	private static Set<String> archiveMetals() throws IOException {
		var result = new HashSet<String>();
		var archive = recipe("reference_archive", "create:mechanical_crafting");
		checkOutput(archive.getAsJsonObject("result"), "cfhcore:reference_archive");
		var keys = archive.getAsJsonObject("key");
		for (var row : archive.getAsJsonArray("pattern")) {
			for (char symbol : row.getAsString().toCharArray()) {
				if (symbol == ' ') {
					continue;
				}
				var input = keys.getAsJsonObject(String.valueOf(symbol));
				if (input.has("items") && input.get("items").getAsString().equals(DISK)) {
					String metal = input.getAsJsonObject("components").get(COMPONENT).getAsString();
					require(result.add(metal), "Duplicate metal in archive " + metal);
				}
			}
		}
		return result;
	}

	private static String item(JsonObject ingredient) {
		return ingredient.get("item").getAsString();
	}

	private static void checkOutput(JsonObject output, String id) {
		require(output.get("id").getAsString().equals(id) && (!output.has("count") || output.get("count").getAsInt() == 1),
			"Expected one " + id);
	}

	private static JsonObject recipe(String name, String type) throws IOException {
		var recipe = json("/data/cfhcore/recipe/precision/" + name + ".json");
		require(recipe.get("type").getAsString().equals(type), "Unexpected recipe type for " + name);
		return recipe;
	}

	private static JsonObject json(String path) throws IOException {
		try (var input = PrecisionAssetsRegression.class.getResourceAsStream(path)) {
			require(input != null, "Missing " + path);
			return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	private static void require(boolean valid, String message) {
		if (!valid) {
			throw new AssertionError(message);
		}
	}
}
