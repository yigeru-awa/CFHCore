package com.onehumanawa.cfhcore.content.processing.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.world.item.crafting.RecipeType;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;

@Pseudo
@Mixin(targets = "com.simibubi.create.compat.jei.CreateJEI", remap = false)
abstract class FanCategoryMixin {
	/** Redirect the BLASTING field reads in CreateJEI.loadCategories suppliers to the fan index. */
	@Redirect(method = {"lambda$loadCategories$2", "lambda$loadCategories$3"}, at = @At(value = "FIELD",
		target = "Lnet/minecraft/world/item/crafting/RecipeType;BLASTING:Lnet/minecraft/world/item/crafting/RecipeType;"),
		require = 2)
	private static RecipeType<?> cfhcore$fanRecipes() {
		return CFHAllContentRegistries.FAN_BLASTING;
	}
}
