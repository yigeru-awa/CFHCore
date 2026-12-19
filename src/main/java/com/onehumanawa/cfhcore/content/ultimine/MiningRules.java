package com.onehumanawa.cfhcore.content.ultimine;

import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config is synced by NeoForge. Resolve tags against the live registry after datapack reloads. */
final class MiningRules {
	// Accept pack-supplied Ultimine data tags without a runtime dependency.
	static final TagKey<Item> DENIED = itemTag("excluded_tools");
	static final TagKey<Item> STRICT = itemTag("excluded_tools/strict");
	static final TagKey<Item> INCLUDED = itemTag("included_tools");
	private static final TagKey<Block> EXCLUDED = blockTag("excluded_blocks");
	private static final TagKey<Block> ALLOWED = blockTag("block_whitelist");
	static final ModConfigSpec SPEC;
	static final ModConfigSpec.IntValue MAX, RESERVE, COOLDOWN;
	static final ModConfigSpec.DoubleValue COST, XP;
	static final ModConfigSpec.BooleanValue TOOL, VALID, STOP, CROPS, TOOLS;
	private static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;

	static {
		var builder = new ModConfigSpec.Builder();
		BLACKLIST = builder.comment("Blocks excluded from Ultimine. Use block IDs or #block_tags.",
			"Example: [\"minecraft:obsidian\", \"#minecraft:logs\"]")
			.defineListAllowEmpty("blacklist", List.<String>of(), () -> "minecraft:obsidian",
				value -> value instanceof String entry && valid(entry));
		MAX = builder.defineInRange("max_blocks", 64, 1, 32768);
		RESERVE = builder.defineInRange("prevent_tool_break", 0, 0, 100);
		COOLDOWN = builder.defineInRange("cooldown_ms", 0, 0, Integer.MAX_VALUE);
		COST = builder.defineInRange("exhaustion_per_block", 20.0, 0.0, 10000.0);
		XP = builder.defineInRange("experience_per_block", 0.0, 0.0, 10000.0);
		TOOL = builder.define("require_tool", false);
		VALID = builder.define("require_valid_tool_for_block", false);
		STOP = builder.define("cancel_on_block_break_fail", false);
		CROPS = builder.define("right_click_harvesting", true);
		TOOLS = builder.define("right_click_tools", true);
		SPEC = builder.build();
	}

	private MiningRules() {}

	private static TagKey<Item> itemTag(String path) {
		return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("ftbultimine", path));
	}

	private static TagKey<Block> blockTag(String path) {
		return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("ftbultimine", path));
	}

	static boolean valid(String entry) {
		String id = entry.startsWith("#") ? entry.substring(1) : entry;
		return id.indexOf(':') > 0 && !id.endsWith(":") && ResourceLocation.tryParse(id) != null;
	}

	static boolean blocked(BlockState state) {
		if (!SPEC.isLoaded() || state.is(EXCLUDED)
				|| !state.is(ALLOWED) && BuiltInRegistries.BLOCK.getTag(ALLOWED).map(tag -> tag.size() > 0).orElse(false)) {
			return true;
		}
		for (String entry : BLACKLIST.get()) {
			if (entry.startsWith("#")) {
				if (state.is(TagKey.create(Registries.BLOCK, ResourceLocation.parse(entry.substring(1))))) {
					return true;
				}
			} else if (entry.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString())) {
				return true;
			}
		}
		return false;
	}
}
