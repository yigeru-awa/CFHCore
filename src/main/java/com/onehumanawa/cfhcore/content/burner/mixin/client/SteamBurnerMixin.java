package com.onehumanawa.cfhcore.content.burner.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import com.onehumanawa.cfhcore.CFHAllBlocks;

import com.tterrag.registrate.util.entry.BlockEntry;

@Mixin(targets = "com.simibubi.create.infrastructure.ponder.scenes.SteamScenes", remap = false)
abstract class SteamBurnerMixin {
	/** Substitute the BLAZE_BURNER field read in SteamScenes.engine for both heat levels. */
	@ModifyExpressionValue(method = "engine",
		at = @At(value = "FIELD", target = "Lcom/simibubi/create/AllBlocks;BLAZE_BURNER:"
			+ "Lcom/tterrag/registrate/util/entry/BlockEntry;"))
	private static BlockEntry<?> cfhcore$burner(BlockEntry<?> original) {
		return CFHAllBlocks.BURNER;
	}
}
