package com.onehumanawa.cfhcore.content.burner.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import com.onehumanawa.cfhcore.CFHAllBlocks;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderScenes;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import com.tterrag.registrate.util.entry.BlockEntry;

@Mixin(value = {AllCreatePonderScenes.class, AllCreatePonderTags.class}, remap = false)
abstract class BurnerGuideMixin {
	/** At the BLAZE_BURNER field read in each register method, attach the heating guide and tag to the forge. */
	@ModifyExpressionValue(method = "register",
		at = @At(value = "FIELD", target = "Lcom/simibubi/create/AllBlocks;BLAZE_BURNER:"
			+ "Lcom/tterrag/registrate/util/entry/BlockEntry;"))
	private static BlockEntry<?> cfhcore$guide(BlockEntry<?> original) {
		return CFHAllBlocks.BURNER;
	}
}
