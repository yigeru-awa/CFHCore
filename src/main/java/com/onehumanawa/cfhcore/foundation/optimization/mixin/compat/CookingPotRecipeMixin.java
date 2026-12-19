package com.onehumanawa.cfhcore.foundation.optimization.mixin.compat;

import java.util.List;
import java.util.function.Predicate;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.world.item.ItemStack;

import net.neoforged.neoforge.common.util.RecipeMatcher;

import com.onehumanawa.cfhcore.foundation.optimization.algorithm.SmallRecipeMatcher;

@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.common.crafting.CookingPotRecipe", remap = false)
abstract class CookingPotRecipeMixin {
	/** Redirect RecipeMatcher.findMatches in matches and retain the native fallback for larger recipes. */
	@Redirect(
		method = "matches(Lnet/neoforged/neoforge/items/wrapper/RecipeWrapper;Lnet/minecraft/world/level/Level;)Z",
		at = @At(value = "INVOKE",
			target = "Lnet/neoforged/neoforge/common/util/RecipeMatcher;findMatches(Ljava/util/List;Ljava/util/List;)[I"),
		require = 1, allow = 1
	)
	private int[] cfhcore$matchSmallRecipe(List<ItemStack> inputs, List<? extends Predicate<ItemStack>> tests) {
		if (inputs.size() != tests.size() || inputs.size() > SmallRecipeMatcher.MAX_INPUTS) {
			return RecipeMatcher.findMatches(inputs, tests);
		}
		return SmallRecipeMatcher.findMatches(inputs, tests);
	}
}
