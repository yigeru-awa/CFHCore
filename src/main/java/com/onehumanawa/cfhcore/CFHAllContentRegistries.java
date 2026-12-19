package com.onehumanawa.cfhcore;

import java.util.HashSet;
import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.onehumanawa.cfhcore.content.precision.OpticalHeadBlock;
import com.onehumanawa.cfhcore.content.precision.OpticalHeadEntity;
import com.onehumanawa.cfhcore.content.precision.OpticalRecipe;
import com.onehumanawa.cfhcore.content.precision.PrecisionItem;
import com.onehumanawa.cfhcore.content.precision.ReferenceDisk;
import com.onehumanawa.cfhcore.content.precision.ReferenceDisk.Metal;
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

	public static final DataComponentType<Metal> REFERENCE_METAL = DataComponentType.<Metal>builder()
		.persistent(StringRepresentable.fromEnum(Metal::values)).build();
	public static final ItemEntry<ReferenceDisk> REFERENCE_DISK = REGISTRATE
		.item("reference_disk", ReferenceDisk::new).register();

	public static final BlockEntry<OpticalHeadBlock> EXPOSURE_HEAD = opticalHead("exposure_head", 4);
	public static final BlockEntry<OpticalHeadBlock> DIFFERENTIAL_ANALYZER = opticalHead("differential_analyzer", 8);
	public static final BlockEntityEntry<OpticalHeadEntity> OPTICAL_HEAD = REGISTRATE
		.blockEntity("optical_head", OpticalHeadEntity::new)
		.validBlocks(EXPOSURE_HEAD, DIFFERENTIAL_ANALYZER)
		.register();

	private static BlockEntry<OpticalHeadBlock> opticalHead(String name, double impact) {
		return REGISTRATE.block(name, OpticalHeadBlock::new)
			.properties(properties -> properties.strength(3).noOcclusion())
			.onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> impact))
			.item(AssemblyOperatorBlockItem::new).build()
			.register();
	}

	/** Visits this mod's registered items, including block items, after registry events have finished. */
	public static void forEachItem(Consumer<Item> action) {
		REGISTRATE.getAll(Registries.ITEM).forEach(entry -> action.accept(entry.get()));
	}

	public static final RecipeType<BlastingRecipe> FAN_BLASTING = RecipeType.simple(CFHCore.location("fan_blasting"));

	public static void register(IEventBus bus) {
		var components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, CFHCore.MOD_ID);
		components.register("reference_metal", () -> REFERENCE_METAL);
		components.register(bus);
		DeferredRegister<RecipeType<?>> types = DeferredRegister.create(Registries.RECIPE_TYPE, CFHCore.MOD_ID);
		types.register("fan_blasting", () -> FAN_BLASTING);
		DeferredRegister<RecipeSerializer<?>> serializers =
			DeferredRegister.create(Registries.RECIPE_SERIALIZER, CFHCore.MOD_ID);
		for (var operation : OpticalRecipe.Operation.values()) {
			types.register(operation.id.getPath(), () -> operation.type);
			serializers.register(operation.id.getPath(), () -> operation.serializer);
		}
		types.register(bus);
		serializers.register(bus);
		var modifiers = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, CFHCore.MOD_ID);
		modifiers.register("campaign", () -> CampaignLoot.CODEC);
		modifiers.register(bus);
		CampaignLoot.register();
		bus.addListener(CFHAllContentRegistries::filterTab);
		for (var device : PrecisionItem.Device.values()) {
			String id = device.name().toLowerCase(Locale.ROOT);
			REGISTRATE.item(id, properties -> new PrecisionItem(properties, device)).register();
		}
		for (String part : new String[]{"journal_bearing", "brass_charge", "tube_bundle", "steam_piston",
				"coated_film", "sensitive_film", "reference_archive", "calibrated_blank"}) {
			REGISTRATE.item(part, Item::new).register();
		}
		for (String metal : new String[]{"iron", "copper", "brass", "gold"}) {
			for (String suffix : new String[]{"_ingot_trace", "_sheet_trace", "_pair"}) {
				REGISTRATE.item(metal + suffix, Item::new).register();
			}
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
		var entries = new HashSet<>(event.getParentEntries());
		entries.addAll(event.getSearchEntries());
		entries.stream().filter(RetiredItems::blocked).forEach(stack ->
			event.remove(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS));
	}

	private CFHAllContentRegistries() {}
}
