package com.onehumanawa.cfhcore;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.onehumanawa.cfhcore.content.burner.BurnerArmType;
import com.onehumanawa.cfhcore.content.burner.BurnerBlock;

import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.tterrag.registrate.Registrate;
import com.tterrag.registrate.util.entry.BlockEntry;

/**
 * CFHCore's block registry. Assets (blockstate / models) are hand-written, so this class
 * only registers the block and lets the data-generation callbacks reference those files.
 */
public class CFHAllBlocks {

	private static final Registrate REGISTRATE = CFHAllContentRegistries.registrate();

	public static final BlockEntry<BurnerBlock> BURNER = REGISTRATE
			.block("burner", BurnerBlock::new)
			.properties(p -> p.mapColor(MapColor.METAL)
					.sound(SoundType.METAL)
					.strength(3.5F)
					.noOcclusion()
					.lightLevel(BlazeBurnerBlock::getLight))
			.blockstate((ctx, prov) -> {})
			// Default loot table = drop self (src/main/resources/data/cfhcore/loot_table/blocks/burner.json)
			.item()
			.model((ctx, prov) -> prov.getExistingFile(prov.modLoc("item/burner")))
			.build()
			.register();

	public static void register(IEventBus bus) {
		DeferredRegister<ArmInteractionPointType> points =
			DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, CFHCore.MOD_ID);
		points.register("burner", BurnerArmType::new);
		points.register(bus);
		bus.addListener(CFHAllBlocks::registerHeat);
	}

	private static void registerHeat(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> BoilerHeater.REGISTRY.register(BURNER.get(), BoilerHeater.BLAZE_BURNER));
	}

	private CFHAllBlocks() {}
}
