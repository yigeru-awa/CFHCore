package com.onehumanawa.cfhcore.content.processing.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.world.item.crafting.RecipeType;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;

@Mixin(targets = "com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes$BlastingType", remap = false)
abstract class FanProcessingMixin {
	/** Redirect the BLASTING field reads in BlastingType.canProcess and process to the fan index. */
	@Redirect(method = {"canProcess", "process"}, at = @At(value = "FIELD",
		target = "Lnet/minecraft/world/item/crafting/RecipeType;BLASTING:Lnet/minecraft/world/item/crafting/RecipeType;"),
		require = 2)
	private RecipeType<?> cfhcore$fanRecipes() {
		return CFHAllContentRegistries.FAN_BLASTING;
	}
}
