package com.onehumanawa.cfhcore.content.processing.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;

@Mixin(AbstractCookingRecipe.class)
abstract class CookingTypeMixin {
	/** At getType RETURN, index decoded blasting recipes exclusively under the fan type on both sides. */
	@Inject(method = "getType", at = @At("RETURN"), cancellable = true)
	private void cfhcore$fanIndex(CallbackInfoReturnable<RecipeType<?>> result) {
		if (result.getReturnValue() == RecipeType.BLASTING) {
			result.setReturnValue(CFHAllContentRegistries.FAN_BLASTING);
		}
	}
}
