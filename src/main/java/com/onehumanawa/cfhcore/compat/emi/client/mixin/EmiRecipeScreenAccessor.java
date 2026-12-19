package com.onehumanawa.cfhcore.compat.emi.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "dev.emi.emi.screen.RecipeScreen", remap = false)
public interface EmiRecipeScreenAccessor {
	/** The arrow spacing follows the configured minimum, even when the current recipe is wider. */
	@Accessor("minimumWidth")
	int cfhcore$minimumWidth();
}
