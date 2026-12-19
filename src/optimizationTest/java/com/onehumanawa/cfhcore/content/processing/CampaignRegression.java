package com.onehumanawa.cfhcore.content.processing;

import java.util.List;

import com.google.gson.JsonParser;

import net.minecraft.resources.ResourceLocation;

public final class CampaignRegression {
	private CampaignRegression() {}

	public static void main(String[] args) {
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
}
