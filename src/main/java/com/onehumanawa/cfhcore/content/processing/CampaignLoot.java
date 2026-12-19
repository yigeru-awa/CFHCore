package com.onehumanawa.cfhcore.content.processing;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Filter newly rolled loot, without scanning existing player inventories or saved containers. */
public final class CampaignLoot extends LootModifier {
	public static final MapCodec<CampaignLoot> CODEC = RecordCodecBuilder.mapCodec(instance ->
		codecStart(instance).apply(instance, CampaignLoot::new));

	public static void register() {
		NeoForge.EVENT_BUS.addListener(CampaignLoot::equipment);
		NeoForge.EVENT_BUS.addListener(CampaignLoot::stations);
	}

	private static void equipment(LivingDropsEvent event) {
		if (!(event.getEntity() instanceof Player)) {
			event.getDrops().removeIf(drop -> RetiredItems.blocked(drop.getItem()));
			event.getDrops().forEach(drop -> RetiredItems.stripMagic(drop.getItem()));
		}
	}

	private static void stations(PlayerInteractEvent.RightClickBlock event) {
		var block = event.getLevel().getBlockState(event.getPos()).getBlock();
		if (RetiredItems.blocked(BuiltInRegistries.BLOCK.getKey(block))) {
			event.setUseBlock(TriState.FALSE);
		}
	}

	private CampaignLoot(LootItemCondition[] conditions) {
		super(conditions);
	}

	@Override
	protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
		loot.removeIf(RetiredItems::blocked);
		loot.forEach(RetiredItems::stripMagic);
		return loot;
	}

	@Override
	public MapCodec<? extends IGlobalLootModifier> codec() {
		return CODEC;
	}
}
