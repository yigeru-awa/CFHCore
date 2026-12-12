package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.List;
import java.util.Locale;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.content.burner.BurnerHeat;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCatalog;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCategory;
import com.onehumanawa.cfhcore.content.recipeworkbench.storage.RecipeChecks;
import com.onehumanawa.cfhcore.content.recipeworkbench.storage.RecipeFilesRegression;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.recipe.HeatCondition;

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
		System.out.println("PASS: draft history, grids, processing metadata, categories, bounded files (5 cases)");
	}

	private static void blankShapedDraft() {
		var draft = new RecipeDraft(RecipeDefinitions.blank(ResourceLocation.withDefaultNamespace("crafting_shaped")));
		var fields = draft.fields();
		require(draft.vanillaGrid() && fields.size() == 10, "blank shaped recipe has no working 3x3 grid");
		require(fields.stream().allMatch(field -> field.item() == null && !field.readOnly()), "draft contains ingredients");
		var history = new DraftHistory();
		var type = ResourceLocation.withDefaultNamespace("crafting");
		history.push(new DraftHistory.State(type, draft.json(), 0, "original"));
		var result = fields.getLast();
		require(result.role() == RecipeDraft.Role.OUTPUT, "blank recipe output not exposed");
		var iron = ResourceLocation.withDefaultNamespace("iron_ingot");
		require(draft.put(result, iron), "cannot fill a result");
		var snapshot = history.undo(new DraftHistory.State(type, draft.json(), 9, "copy"));
		require(new RecipeDraft(snapshot.json()).fields().getLast().item() == null, "undo did not isolate the draft");
		require(history.redo(snapshot).json().equals(draft.json()), "redo lost the result");
		require(draft.put(draft.fields().getLast(), null)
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
		require(draft.put(draft.fields().get(3), null) && !draft.json().getAsJsonObject("key").has("A"),
			"unused key remains");

		var mechanical = RecipeDefinitions.blank(ResourceLocation.parse("create:mechanical_crafting"));
		draft = new RecipeDraft(mechanical);
		require(draft.side() == 5 && draft.resize(9), "mechanical grid cannot grow");
		require(draft.assign(draft.fields().getFirst(), "#c:ingots/iron"), "tag assignment failed");
		draft.transform(true);
		require("#c:ingots/iron".equals(draft.fields().get(8).item()) && !draft.resize(5), "lossy grid shrink");
		draft.transform(false);
		require(draft.resize(3) && "#c:ingots/iron".equals(draft.fields().getFirst().item()), "mirror or resize lost tag");
	}

	private static void processingMetadata() {
		JsonObject sample = JsonParser.parseString("""
			{"type":"create:mixing","ingredients":[{"item":"minecraft:iron_ingot"},
			 {"type":"neoforge:single","fluid":"minecraft:water","amount":100}],
			 "results":[{"id":"minecraft:iron_nugget","count":2,"chance":0.5,"components":{"test:data":42}}],
			 "heat_requirement":"heated"}
			""").getAsJsonObject();
		var draft = new RecipeDraft(sample);
		var fields = draft.fields();
		require(fields.size() == 3 && fields.get(1).fluid() && !fields.getLast().fluid(), "fluid field misclassified");
		var gold = ResourceLocation.withDefaultNamespace("gold_nugget");
		require(draft.put(fields.getLast(), gold), "cannot edit output");
		var expected = sample.deepCopy();
		expected.getAsJsonArray("results").get(0).getAsJsonObject().addProperty("id", gold.toString());
		require(draft.json().equals(expected), "editing the result lost mod metadata");
		var heat = new BurnerHeat();
		String requirement = draft.json().get("heat_requirement").getAsString();
		var required = HeatCondition.valueOf(requirement.toUpperCase(Locale.ROOT));
		require(!required.testBlazeBurner(heat.level()), "unlit burner satisfies a heated recipe");
		require(heat.feed(1600, false, false, true) && heat.remaining() == 0, "simulation consumed fuel");
		require(heat.feed(1600, false, false, false) && required.testBlazeBurner(heat.level()), "coal did not heat");
		require(!heat.feed(1600, false, false, false), "arm overfilled a hot burner");
		require(heat.feed(3200, true, false, false) && HeatCondition.SUPERHEATED.testBlazeBurner(heat.level()),
			"cake did not upgrade ordinary heat");
		require(!heat.feed(1600, false, true, false) && heat.remaining() == 3200, "coal displaced a cake");
		for (int tick = 0; tick < 3200; tick++) {
			heat.tick();
		}
		require(heat.remaining() == 5000 && heat.level() == HeatLevel.KINDLED, "missing residual heat");
		heat.restore(125, false);
		heat.tick();
		require(heat.level() == HeatLevel.FADING && required.testBlazeBurner(heat.level()), "embers stopped heating");
		require(heat.feed(1600, false, false, false) && heat.remaining() == 1724, "refill lost the remaining fuel");
		require(draft.assign(fields.get(1), "#c:milk"), "cannot change fluid to tag");
		var fluid = draft.json().getAsJsonArray("ingredients").get(1).getAsJsonObject();
		require(fluid.get("type").getAsString().equals("neoforge:tag") && !fluid.has("fluid")
			&& fluid.get("amount").getAsInt() == 100, "fluid conversion corrupted the payload");
		require(draft.changeList(fields.getLast(), RecipeDraft.Operation.COPY), "cannot duplicate output");
		var copy = draft.fields().getLast();
		copy.setNumber("count", 4);
		copy.setNumber("chance", RecipeEditScreen.number("percent", "12.5"));
		require("12.5".equals(RecipeEditScreen.percent(copy.number("chance", "0")))
			&& "2".equals(fields.getLast().number("count", "")), "duplicate edited the original stack");
		require(draft.changeList(copy, RecipeDraft.Operation.EARLIER), "cannot move a slot");
		require("2".equals(draft.fields().getLast().number("count", "")), "slot order incorrect");
		require(draft.changeList(draft.fields().getLast(), RecipeDraft.Operation.REMOVE), "cannot remove output");
		draft.add(RecipeDraft.Role.OUTPUT, true);
		require(draft.fields().getLast().fluid() && !draft.assign(draft.fields().getLast(), "#c:milk"),
			"fluid output accepts a tag");
		require(RecipeChecks.parse(draft.json().toString()).equals(draft.json()), "JSON round trip lost metadata");

		var assembly = new RecipeDraft(RecipeDefinitions.blank(ResourceLocation.parse("create:sequenced_assembly")));
		AssemblySteps.append(assembly.json(), "create:deploying");
		AssemblySteps.append(assembly.json(), "create:filling");
		String transition = "create:incomplete_precision_mechanism";
		require(assembly.assign(assembly.fields().get(1), transition), "cannot edit transitional item");
		require(assembly.fields().get(3).fluid(), "spout fluid is inaccessible");
		var sequence = assembly.json().getAsJsonArray("sequence");
		require(RecipeDraft.changeList(sequence, 1, RecipeDraft.Operation.EARLIER), "cannot move spout step");
		for (var step : sequence) {
			var input = step.getAsJsonObject().getAsJsonArray("ingredients").get(0).getAsJsonObject();
			var output = step.getAsJsonObject().getAsJsonArray("results").get(0).getAsJsonObject();
			require(input.get("item").getAsString().equals(transition) && output.get("id").getAsString().equals(transition),
				"assembly step no longer references the transitional item");
		}
	}

	private static void require(boolean condition, String reason) {
		if (!condition) throw new AssertionError(reason);
	}
}
