package com.onehumanawa.cfhcore;

import java.util.ArrayList;
import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.RecipeType;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.onehumanawa.cfhcore.content.precision.analysis.Metal;
import com.onehumanawa.cfhcore.content.precision.analysis.PrecisionItem;
import com.onehumanawa.cfhcore.content.precision.analysis.ReferenceDisk;
import com.onehumanawa.cfhcore.content.precision.optics.OpticalHeadBlock;
import com.onehumanawa.cfhcore.content.precision.optics.OpticalHeadEntity;
import com.onehumanawa.cfhcore.content.precision.optics.OpticalRecipe.Operation;
import com.onehumanawa.cfhcore.content.processing.CampaignLoot;
import com.onehumanawa.cfhcore.content.processing.RetiredItems;

import com.simibubi.create.AllItems;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.processing.AssemblyOperatorBlockItem;
import com.tterrag.registrate.Registrate;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import com.tterrag.registrate.util.nullness.NonNullBiConsumer;
import com.tterrag.registrate.util.nullness.NonNullFunction;

/** Registers campaign content through one Registrate instance and NeoForge's typed registries. */
public final class CFHAllContentRegistries {
	private static final Registrate REGISTRATE = Registrate.create(CFHCore.MOD_ID);
	private static final String BLASTING_ID = "fan_blasting";

	// Establish the default tab before declaring any item or block item.
	public static final RegistryEntry<CreativeModeTab, CreativeModeTab> CREATIVE_TAB = REGISTRATE
		.defaultCreativeTab("core", tab -> tab
			.icon(() -> AllItems.BUILDERS_TEA.asStack())
			.withTabsBefore(CreativeModeTabs.SPAWN_EGGS))
		.register();

	public static final DataComponentType<Metal> REFERENCE_METAL = DataComponentType.<Metal>builder()
		.persistent(StringRepresentable.fromEnum(Metal::values)).build();
	public static final ItemEntry<ReferenceDisk> REFERENCE_DISK = item("reference_disk", ReferenceDisk::new);

	public static final BlockEntry<OpticalHeadBlock> EXPOSURE_HEAD =
		opticalHead("exposure_head", Operation.EXPOSURE, 4);
	public static final BlockEntry<OpticalHeadBlock> DIFFERENTIAL_ANALYZER =
		opticalHead("differential_analyzer", Operation.ANALYSIS, 8);
	public static final BlockEntityEntry<OpticalHeadEntity> OPTICAL_HEAD = REGISTRATE
		.blockEntity("optical_head", OpticalHeadEntity::new)
		.validBlocks(EXPOSURE_HEAD, DIFFERENTIAL_ANALYZER)
		.register();

	public static final RecipeType<BlastingRecipe> FAN_BLASTING = RecipeType.simple(CFHCore.location(BLASTING_ID));

	private CFHAllContentRegistries() {}

	public static void register(IEventBus bus) {
		var components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, CFHCore.MOD_ID);
		components.register("reference_metal", () -> REFERENCE_METAL);
		components.register(bus);
		registerRecipes(bus);
		registerLoot(bus);
		bus.addListener(CFHAllContentRegistries::filterTab);
		registerItems();
	}

	private static BlockEntry<OpticalHeadBlock> opticalHead(String name, Operation operation, double impact) {
		// The oriented block and composite inventory models are maintained together with the optical partials.
		return REGISTRATE.block(name, properties -> new OpticalHeadBlock(properties, operation))
			.properties(properties -> properties.strength(3).noOcclusion())
			.onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> impact))
			.blockstate(NonNullBiConsumer.noop())
			.item(AssemblyOperatorBlockItem::new).model(NonNullBiConsumer.noop()).build()
			.register();
	}

	/** Hand-authored models include component overrides and need not have a texture named after the item. */
	private static <T extends Item> ItemEntry<T> item(String name, NonNullFunction<Item.Properties, T> factory) {
		return REGISTRATE.item(name, factory).model(NonNullBiConsumer.noop()).register();
	}

	/** Visits this mod's registered items, including block items, after registry events have finished. */
	public static void forEachItem(Consumer<Item> action) {
		REGISTRATE.getAll(Registries.ITEM).forEach(entry -> action.accept(entry.get()));
	}

	private static void registerRecipes(IEventBus bus) {
		var types = DeferredRegister.create(Registries.RECIPE_TYPE, CFHCore.MOD_ID);
		types.register(BLASTING_ID, () -> FAN_BLASTING);
		var serializers = DeferredRegister.create(Registries.RECIPE_SERIALIZER, CFHCore.MOD_ID);
		for (var operation : Operation.values()) {
			String path = operation.id.getPath();
			types.register(path, () -> operation.type);
			serializers.register(path, () -> operation.serializer);
		}
		types.register(bus);
		serializers.register(bus);
	}

	private static void registerLoot(IEventBus bus) {
		var modifiers = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, CFHCore.MOD_ID);
		modifiers.register("campaign", () -> CampaignLoot.CODEC);
		modifiers.register(bus);
		CampaignLoot.register();
	}

	private static void registerItems() {
		for (var device : PrecisionItem.Device.values()) {
			String id = device.name().toLowerCase(Locale.ROOT);
			item(id, properties -> new PrecisionItem(properties, device));
		}
		parts("journal_bearing", "brass_charge", "tube_bundle", "steam_piston");
		parts("coated_film", "sensitive_film", "reference_archive", "calibrated_blank");
		for (var metal : Metal.values()) {
			String id = metal.getSerializedName();
			parts(id + "_ingot_trace", id + "_sheet_trace", id + "_pair");
		}
	}

	private static void parts(String... ids) {
		for (String id : ids) {
			item(id, Item::new);
		}
	}

	private static void filterTab(BuildCreativeModeTabContentsEvent event) {
		if (event.getTab() == CREATIVE_TAB.get()) {
			for (Metal metal : Metal.values()) {
				if (metal != Metal.IRON) {
					event.accept(ReferenceDisk.stack(metal, 1));
				}
			}
		}
		// The event exposes live, immutable views. Only retain entries that must be removed.
		var parents = event.getParentEntries();
		var removals = new ArrayList<ItemStack>();
		for (var stack : parents) {
			if (RetiredItems.blocked(stack)) {
				removals.add(stack);
			}
		}
		for (var stack : event.getSearchEntries()) {
			if (!parents.contains(stack) && RetiredItems.blocked(stack)) {
				removals.add(stack);
			}
		}
		for (var stack : removals) {
			event.remove(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
		}
	}
}
