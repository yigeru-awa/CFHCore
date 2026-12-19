package com.onehumanawa.cfhcore.compat.sliceanddice.mixin;

import java.util.ArrayList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import com.llamalad7.mixinextras.sugar.Local;
import com.possible_triangle.sliceanddice.recipe.CuttingProcessingRecipe;

@Pseudo
@Mixin(targets = "com.possible_triangle.sliceanddice.block.slicer.SlicerBlockEntity", remap = false)
abstract class SlicerRecipeMixin {
	@Shadow private ItemStack _heldItem;

	/** In recipeFor, cancel at NEW ArrayList after evaluating the reload-aware candidates in order. */
	@Inject(method = "recipeFor(Lnet/minecraft/world/item/ItemStack;)"
		+ "Lcom/possible_triangle/sliceanddice/recipe/CuttingProcessingRecipe;",
			at = @At(value = "NEW", target = "(I)Ljava/util/ArrayList;"), cancellable = true, require = 1, allow = 1)
	private void cfhcore$firstCuttingRecipe(ItemStack input, CallbackInfoReturnable<CuttingProcessingRecipe> cir,
			@Local(index = 4) Iterable<?> candidates) {
		if (candidates.getClass() != ArrayList.class) {
			return;
		}
		for (Object candidate : candidates) {
			// RecipeFinder's original predicate has already restricted the list to cutting recipes.
			CuttingProcessingRecipe recipe = (CuttingProcessingRecipe) ((RecipeHolder<?>) candidate).value();
			if (recipe.getIngredients().get(0).test(input)
					&& recipe.getParams().getTool().test(_heldItem)) {
				cir.setReturnValue(recipe);
				return;
			}
		}
		cir.setReturnValue(null);
	}
}
