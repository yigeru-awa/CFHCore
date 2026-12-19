package com.onehumanawa.cfhcore;

import java.util.HashSet;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.onehumanawa.cfhcore.content.processing.CampaignLoot;
import com.onehumanawa.cfhcore.content.processing.RetiredItems;

import com.simibubi.create.AllItems;
import com.tterrag.registrate.Registrate;
import com.tterrag.registrate.util.entry.RegistryEntry;

/**
 * CFHCore's Registrate entry point. Every registry class in {@code content} shares this
 * single instance, the same way Create uses its own {@code CreateRegistrate}.
 */
public final class CFHAllContentRegistries {

	private static final Registrate REGISTRATE = Registrate.create(CFHCore.MOD_ID);

	/**
	 * The mod's own creative tab, "CFH Core", carrying components
	 * registered through this Registrate instance (items join the tab automatically).
	 */
	public static final RegistryEntry<CreativeModeTab, CreativeModeTab> CREATIVE_TAB = REGISTRATE
			.defaultCreativeTab("core", tab -> tab
					.icon(() -> AllItems.BUILDERS_TEA.asStack())
					.withTabsBefore(CreativeModeTabs.SPAWN_EGGS))
			.register();

	public static final RecipeType<BlastingRecipe> FAN_BLASTING = RecipeType.simple(CFHCore.location("fan_blasting"));

	public static void register(IEventBus bus) {
		DeferredRegister<RecipeType<?>> types = DeferredRegister.create(Registries.RECIPE_TYPE, CFHCore.MOD_ID);
		types.register("fan_blasting", () -> FAN_BLASTING);
		types.register(bus);
		var modifiers = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, CFHCore.MOD_ID);
		modifiers.register("campaign", () -> CampaignLoot.CODEC);
		modifiers.register(bus);
		CampaignLoot.register();
		bus.addListener(CFHAllContentRegistries::filterTab);
		for (String part : new String[]{"journal_bearing", "brass_charge", "tube_bundle", "steam_piston"}) {
			REGISTRATE.item(part, Item::new).register();
		}
	}

	private static void filterTab(BuildCreativeModeTabContentsEvent event) {
		var entries = new HashSet<>(event.getParentEntries());
		entries.addAll(event.getSearchEntries());
		entries.stream().filter(RetiredItems::blocked).forEach(stack ->
			event.remove(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS));
	}

	private CFHAllContentRegistries() {}
}
