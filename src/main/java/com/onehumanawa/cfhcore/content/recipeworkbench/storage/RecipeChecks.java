package com.onehumanawa.cfhcore.content.recipeworkbench.storage;

import java.io.IOException;
import java.io.StringReader;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;

import com.simibubi.create.content.fluids.transfer.EmptyingRecipe;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;

/** Shared preflight checks for workbench writes. Create's codecs check maxima but some machines require minima. */
public final class RecipeChecks {
	private static final Gson GSON = new Gson();

	private RecipeChecks() {
	}

	/** Use the same strict reader for the clipboard, server writes and reloads. */
	public static JsonObject parse(String text) {
		try (var reader = new JsonReader(new StringReader(text))) {
			var tree = GSON.getAdapter(JsonElement.class).read(reader);
			if (!tree.isJsonObject() || reader.peek() != JsonToken.END_DOCUMENT) {
				throw new IllegalArgumentException("Expected exactly one recipe object");
			}
			checkDepth(tree, 0);
			return tree.getAsJsonObject();
		} catch (IOException | RuntimeException failure) {
			throw new IllegalArgumentException("Invalid recipe JSON", failure);
		}
	}

	// Leave room for nested data components while keeping recursive codecs and pretty printing bounded.
	private static void checkDepth(JsonElement value, int depth) {
		if (depth > 64) {
			throw new IllegalArgumentException("Recipe JSON is too deeply nested");
		}
		if (value.isJsonArray()) {
			value.getAsJsonArray().forEach(child -> checkDepth(child, depth + 1));
		} else if (value.isJsonObject()) {
			value.getAsJsonObject().entrySet().forEach(entry -> checkDepth(entry.getValue(), depth + 1));
		}
	}

	public static boolean fits(String json) {
		try {
			RecipeFiles.bytes(json);
			return true;
		} catch (IllegalArgumentException ex) {
			return false;
		}
	}

	public static ResourceLocation target(String suffix) {
		ResourceLocation id = ResourceLocation.tryParse("cfhcore:workbench/" + suffix.trim());
		try {
			RecipeFiles.validateId(id);
			return id;
		} catch (IllegalArgumentException ex) {
			return null;
		}
	}

	public static void validate(Recipe<?> recipe) {
		if (recipe instanceof ProcessingRecipe<?, ?> process) {
			int inputs = process.getIngredients().size();
			if (inputs == 0 && process.getFluidIngredients().isEmpty()) {
				throw new IllegalArgumentException("Missing input");
			}
			if (process.getRollableResults().isEmpty() && process.getFluidResults().isEmpty()) {
				throw new IllegalArgumentException("Missing output");
			}
			if (process instanceof ItemApplicationRecipe && inputs < 2) {
				throw new IllegalArgumentException("Missing held item");
			}
			if (process instanceof FillingRecipe && (inputs == 0 || process.getFluidIngredients().isEmpty())) {
				throw new IllegalArgumentException("Filling requires an item and a fluid input");
			}
			if (process instanceof EmptyingRecipe && process.getFluidResults().isEmpty()) {
				throw new IllegalArgumentException("Emptying requires a fluid output");
			}
			for (var result : process.getRollableResults()) {
				if (result.getStack().isEmpty() || !(result.getChance() > 0 && result.getChance() <= 1)) {
					throw new IllegalArgumentException("Invalid item or chance");
				}
			}
		} else if (recipe instanceof SequencedAssemblyRecipe assembly) {
			if (assembly.getSequence().isEmpty() || assembly.getLoops() < 1 || assembly.resultPool.isEmpty()) {
				throw new IllegalArgumentException("Incomplete sequenced assembly");
			}
			for (var step : assembly.getSequence()) {
				validate(step.getRecipe());
			}
		}
	}
}
