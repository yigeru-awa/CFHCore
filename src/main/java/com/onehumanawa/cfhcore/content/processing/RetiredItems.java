package com.onehumanawa.cfhcore.content.processing;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;

/** Shared exclusions for the Overworld campaign. Keep ordinary materials such as quartz and obsidian. */
public final class RetiredItems {
	private static final Set<ResourceLocation> EXCLUDED = Stream.of(
		"minecraft:blast_furnace", "minecraft:smithing_table", "minecraft:ancient_debris", "minecraft:lodestone",
		"minecraft:respawn_anchor", "minecraft:recovery_compass", "minecraft:echo_shard", "minecraft:elytra",
		"minecraft:phantom_membrane", "minecraft:dragon_breath", "minecraft:dragon_egg", "minecraft:dragon_head",
		"minecraft:totem_of_undying", "minecraft:enchanted_golden_apple", "minecraft:enchanted_book",
		"minecraft:enchanting_table", "minecraft:experience_bottle", "minecraft:knowledge_book",
		"minecraft:brewing_stand", "minecraft:lingering_potion", "minecraft:splash_potion", "minecraft:tipped_arrow",
		"minecraft:spectral_arrow", "minecraft:blaze_powder", "minecraft:blaze_rod", "minecraft:ghast_tear",
		"minecraft:fermented_spider_eye", "minecraft:glistering_melon_slice", "minecraft:magma_cream",
		"minecraft:beacon", "minecraft:conduit", "minecraft:heart_of_the_sea", "minecraft:ominous_bottle",
		"minecraft:ominous_trial_key", "minecraft:trial_key", "minecraft:trial_spawner", "minecraft:vault",
		"minecraft:breeze_rod", "minecraft:wind_charge", "minecraft:heavy_core", "minecraft:mace",
		"minecraft:crying_obsidian", "minecraft:shroomlight", "minecraft:weeping_vines", "minecraft:twisting_vines",
		"minecraft:suspicious_stew", "minecraft:fire_charge", "minecraft:reinforced_deepslate",
		"minecraft:light", "minecraft:debug_stick", "minecraft:barrier", "minecraft:structure_void",
		"minecraft:structure_block", "minecraft:jigsaw", "minecraft:command_block_minecart",
		"create:empty_blaze_burner", "create:blaze_burner", "create:blaze_cake_base", "create:blaze_cake",
		"create:creative_blaze_cake", "create:cinder_flour", "create:haunted_bell", "create:experience_nugget",
		"create:experience_block", "farmersdelight:nether_salad")
		.map(ResourceLocation::parse)
		.collect(Collectors.toUnmodifiableSet());

	// Only runtime registry IDs are cached. Never retain arbitrary recipe IDs or stack components across reloads.
	private static final Map<ResourceLocation, Boolean> REGISTRY_RULES = new ConcurrentHashMap<>();

	private static final Pattern FAMILIES = Pattern.compile(
		"(^|[/_])(smithing_template|netherite|netherrack|nether|ender|shulker|chorus|purpur|sculk|wither|command_block|"
			+ "warped|crimson|blackstone|froglight|soul|infested)(_|$)");
	private static final Pattern VANILLA = Pattern.compile(
		"^(end_|zombified_piglin|zoglin|piglin|hoglin|strider|blaze_|ghast|"
			+ "magma_cube|phantom|warden|breeze|enderman|endermite|evoker|vex|witch|allay|ravager)");

	private RetiredItems() {}

	public static boolean blocked(ResourceLocation id) {
		if (id == null) {
			return false;
		}
		String path = id.getPath();
		return EXCLUDED.contains(id) || FAMILIES.matcher(path).find()
			|| id.getNamespace().equals("minecraft") && VANILLA.matcher(path).find();
	}

	public static boolean blocked(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		if (stack.is(Items.POTION)) {
			return !stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
		}
		return blockedRegistryEntry(BuiltInRegistries.ITEM.getKey(stack.getItem()));
	}

	static boolean blockedRegistryEntry(ResourceLocation id) {
		return id != null && REGISTRY_RULES.computeIfAbsent(id, RetiredItems::blocked);
	}

	/** For use with removeIf on generated loot. Existing player inventories are never passed here. */
	static boolean discardLoot(ItemStack stack) {
		if (blocked(stack)) {
			return true;
		}
		stripMagic(stack);
		return false;
	}

	public static boolean discardTrade(MerchantOffer offer) {
		if (blocked(offer.getResult()) || blocked(offer.getBaseCostA()) || blocked(offer.getCostB())) {
			return true;
		}
		stripMagic(offer.getResult());
		return false;
	}

	private static void stripMagic(ItemStack stack) {
		if (!stack.isEmpty()) {
			if (stack.has(DataComponents.TRIM)) {
				stack.remove(DataComponents.TRIM);
			}
			if (stack.isEnchanted()) {
				stack.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
			}
		}
	}
}
