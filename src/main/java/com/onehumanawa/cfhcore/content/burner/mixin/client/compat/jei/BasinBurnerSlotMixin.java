package com.onehumanawa.cfhcore.content.burner.mixin.client.compat.jei;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import com.onehumanawa.cfhcore.CFHAllBlocks;

import com.tterrag.registrate.util.entry.BlockEntry;

@Pseudo
@Mixin(targets = "com.simibubi.create.compat.jei.category.BasinCategory", remap = false)
abstract class BasinBurnerSlotMixin {
	/** Substitute the BLAZE_BURNER field read in BasinCategory.setRecipe for every heated slot. */
	@ModifyExpressionValue(method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;"
		+ "Lcom/simibubi/create/content/processing/basin/BasinRecipe;Lmezz/jei/api/recipe/IFocusGroup;)V",
		at = @At(value = "FIELD", target = "Lcom/simibubi/create/AllBlocks;BLAZE_BURNER:"
			+ "Lcom/tterrag/registrate/util/entry/BlockEntry;"))
	private BlockEntry<?> cfhcore$burner(BlockEntry<?> original) {
		return CFHAllBlocks.BURNER;
	}
}
