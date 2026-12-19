package com.onehumanawa.cfhcore.content.ultimine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config is synced by NeoForge. Resolve tags against the live registry after datapack reloads. */
final class MiningRules {
	// Accept pack-supplied Ultimine data tags without a runtime dependency.
	private static final TagKey<Item> DENIED = itemTag("excluded_tools");
	private static final TagKey<Item> STRICT = itemTag("excluded_tools/strict");
	private static final TagKey<Item> INCLUDED = itemTag("included_tools");
	private static final TagKey<Block> EXCLUDED = blockTag("excluded_blocks");
	private static final TagKey<Block> ALLOWED = blockTag("block_whitelist");
	static final ModConfigSpec SPEC;
	static final ModConfigSpec.IntValue MAX_BLOCKS;
	static final ModConfigSpec.IntValue DURABILITY_RESERVE;
	static final ModConfigSpec.IntValue COOLDOWN_MILLIS;
	static final ModConfigSpec.DoubleValue EXHAUSTION_PER_BLOCK;
	static final ModConfigSpec.DoubleValue EXPERIENCE_PER_BLOCK;
	static final ModConfigSpec.BooleanValue REQUIRE_TOOL;
	static final ModConfigSpec.BooleanValue REQUIRE_CORRECT_TOOL;
	static final ModConfigSpec.BooleanValue STOP_ON_FAILURE;
	static final ModConfigSpec.BooleanValue HARVEST_CROPS;
	static final ModConfigSpec.BooleanValue USE_TOOLS;
	private static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;

	private static volatile BlockFilter cachedFilter;

	static {
		var builder = new ModConfigSpec.Builder();
		BLACKLIST = builder.comment("Blocks excluded from Ultimine. Use block IDs or #block_tags.",
			"Example: [\"minecraft:obsidian\", \"#minecraft:logs\"]")
			.defineListAllowEmpty("blacklist", List.<String>of(), () -> "minecraft:obsidian",
				value -> value instanceof String entry && valid(entry));
		MAX_BLOCKS = builder.defineInRange("max_blocks", 64, 1, 32768);
		DURABILITY_RESERVE = builder.defineInRange("prevent_tool_break", 0, 0, 100);
		COOLDOWN_MILLIS = builder.defineInRange("cooldown_ms", 0, 0, Integer.MAX_VALUE);
		EXHAUSTION_PER_BLOCK = builder.defineInRange("exhaustion_per_block", 20.0, 0.0, 10000.0);
		EXPERIENCE_PER_BLOCK = builder.defineInRange("experience_per_block", 0.0, 0.0, 10000.0);
		REQUIRE_TOOL = builder.define("require_tool", false);
		REQUIRE_CORRECT_TOOL = builder.define("require_valid_tool_for_block", false);
		STOP_ON_FAILURE = builder.define("cancel_on_block_break_fail", false);
		HARVEST_CROPS = builder.define("right_click_harvesting", true);
		USE_TOOLS = builder.define("right_click_tools", true);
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

	static boolean ready(Player player, ItemStack tool) {
		if (!SPEC.isLoaded() || !player.isAlive() || player.isSpectator() || !player.getAbilities().mayBuild
				|| player.getMainHandItem() != tool || tool.is(DENIED) || tool.is(STRICT)
				|| player.getOffhandItem().is(STRICT)) {
			return false;
		}
		if (player.isCreative()) {
			return true;
		}
		var food = player.getFoodData();
		boolean damageable = tool.isDamageableItem();
		return food.getFoodLevel() > 0
			&& food.getExhaustionLevel() <= 4 * (food.getSaturationLevel() + food.getFoodLevel())
			&& (!REQUIRE_TOOL.get() || damageable || tool.is(INCLUDED))
			&& (!damageable || tool.getMaxDamage() - tool.getDamageValue() > DURABILITY_RESERVE.get());
	}

	/** Snapshot configured names once per selection, but always match against live tags. */
	static BlockFilter blockFilter() {
		var entries = BLACKLIST.get();
		boolean restrict = BuiltInRegistries.BLOCK.getTag(ALLOWED).map(tag -> tag.size() > 0).orElse(false);
		var filter = cachedFilter;
		if (filter == null || filter.restrict != restrict || !filter.entries.equals(entries)) {
			filter = new BlockFilter(entries, restrict);
			cachedFilter = filter;
		}
		return filter;
	}

	static final class BlockFilter {
		private final List<String> entries;
		private final boolean restrict;
		private final Set<ResourceLocation> blocks = new HashSet<>();
		private final List<TagKey<Block>> tags = new ArrayList<>();

		BlockFilter(List<? extends String> entries, boolean restrict) {
			this.entries = List.copyOf(entries);
			this.restrict = restrict;
			for (String entry : this.entries) {
				if (entry.startsWith("#")) {
					tags.add(TagKey.create(Registries.BLOCK, ResourceLocation.parse(entry.substring(1))));
				} else {
					blocks.add(ResourceLocation.parse(entry));
				}
			}
		}

		boolean blocked(BlockState state) {
			if (state.is(EXCLUDED) || restrict && !state.is(ALLOWED)
					|| !blocks.isEmpty() && blocks.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) {
				return true;
			}
			for (int i = 0; i < tags.size(); i++) {
				if (state.is(tags.get(i))) {
					return true;
				}
			}
			return false;
		}
	}
}
