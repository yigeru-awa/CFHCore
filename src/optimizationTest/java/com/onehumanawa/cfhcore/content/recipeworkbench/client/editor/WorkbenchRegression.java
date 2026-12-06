package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCatalog;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCategory;
import com.onehumanawa.cfhcore.content.recipeworkbench.storage.RecipeFilesRegression;

/** Runs without a game, a JEI runtime, or an EMI runtime. */
public final class WorkbenchRegression {
	private WorkbenchRegression() {
	}

	public static void main(String[] args) throws Exception {
		blankShapedDraft();
		shapedSharedKey();
		processingMetadata();
		categoryWithoutRecipes();
		RecipeFilesRegression.verify();
		System.out.println("PASS: blank draft, shaped grid isolation, processing metadata, category declarations, bounded recipe files (5 cases)");
	}

	private static void blankShapedDraft() {
		var draft = new RecipeDraft(RecipeDefinitions.blank(ResourceLocation.withDefaultNamespace("crafting_shaped")));
		var fields = draft.fields();
		require(draft.vanillaGrid() && fields.size() == 10, "blank shaped recipe has no working 3x3 grid");
		require(fields.stream().allMatch(field -> field.item() == null && !field.readOnly()), "draft contains ingredients");
		var result = fields.getLast();
		require(result.role() == RecipeDraft.Role.OUTPUT, "blank recipe output not exposed");
		var iron = ResourceLocation.withDefaultNamespace("iron_ingot");
		require(draft.put(result, iron) && draft.put(draft.fields().getLast(), null)
			&& draft.fields().getLast().item() == null, "clearing a result must keep an editable empty slot");
	}

	private static void categoryWithoutRecipes() {
		String source = "TEST";
		var entry = new ViewerCategory(ResourceLocation.fromNamespaceAndPath("test", "empty"), Component.literal("Empty"),
			source, "ExampleEmptyCategory", (graphics, x, y, delta) -> { }, () -> {
				throw new AssertionError("listing a category must not query for example recipes");
			});
		int before = ViewerCatalog.revision();
		ViewerCatalog.register(source, () -> List.of(entry));
		try {
			require(ViewerCatalog.categories().equals(List.of(entry)) && ViewerCatalog.sources().equals(List.of(source))
				&& ViewerCatalog.revision() > before, "registered category missing from the catalog");
		} finally {
			ViewerCatalog.unregister(source);
		}
		require(ViewerCatalog.categories().isEmpty(), "unregistered category leaked into the next session");
	}

	private static void shapedSharedKey() {
		var template = JsonParser.parseString("""
			{"type":"minecraft:crafting_shaped","key":{"A":{"item":"minecraft:oak_planks"}},
			 "pattern":["A","A"],"result":{"id":"minecraft:stick","count":4}}
			""").getAsJsonObject();
		var draft = new RecipeDraft(template);
		var iron = ResourceLocation.withDefaultNamespace("iron_ingot");
		require(draft.fields().size() == 10 && draft.put(draft.fields().get(0), iron), "cannot edit first cell");
		require(iron.toString().equals(draft.fields().get(0).item()), "cell did not update");
		require("minecraft:oak_planks".equals(draft.fields().get(3).item()), "another cell sharing the key changed");
		require(template.getAsJsonArray("pattern").size() == 2, "source template was mutated");
		require(draft.put(draft.fields().get(3), null) && !draft.json().getAsJsonObject("key").has("A"), "unused key remains");
	}

	private static void processingMetadata() {
		JsonObject sample = JsonParser.parseString("""
			{"type":"create:mixing","ingredients":[{"item":"minecraft:iron_ingot"},{"fluid":"minecraft:water","amount":100}],
			 "results":[{"id":"minecraft:iron_nugget","count":2,"chance":0.5}],"heat_requirement":"heated"}
			""").getAsJsonObject();
		var draft = new RecipeDraft(sample);
		var fields = draft.fields();
		require(fields.size() == 2 && fields.getLast().role() == RecipeDraft.Role.OUTPUT, "unexpected fluid or output field");
		var gold = ResourceLocation.withDefaultNamespace("gold_nugget");
		require(draft.put(fields.getLast(), gold), "cannot edit output");
		var expected = sample.deepCopy();
		expected.getAsJsonArray("results").get(0).getAsJsonObject().addProperty("id", gold.toString());
		require(draft.json().equals(expected), "editing the result lost mod metadata");
	}

	private static void require(boolean condition, String reason) {
		if (!condition) throw new AssertionError(reason);
	}
}
