package com.onehumanawa.cfhcore.compat.emi.client.mixin.jemi;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.onehumanawa.cfhcore.compat.emi.client.TagRecipeWidget;

import dev.emi.emi.api.widget.WidgetHolder;
import dev.emi.emi.jemi.JemiPlugin;
import mezz.jei.api.recipe.category.IRecipeCategory;

@Pseudo
@Mixin(targets = "dev.emi.emi.jemi.JemiRecipe", remap = false)
abstract class JemiTagRecipeMixin<T> {
	@Shadow public IRecipeCategory<T> category;
	@Shadow public T recipe;

	/** At addWidgets HEAD, keep tag slots with the JEI scroll grid that positions them. */
	@Inject(method = "addWidgets", at = @At("HEAD"), cancellable = true, require = 0)
	private void cfhcore$nativeTagLayout(WidgetHolder holder, CallbackInfo ci) {
		if (!category.getClass().getName().equals("mezz.jei.library.plugins.jei.tags.TagInfoRecipeCategory")
				|| JemiPlugin.runtime == null) {
			return;
		}
		var runtime = JemiPlugin.runtime;
		var focuses = runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
		runtime.getRecipeManager().createRecipeLayoutDrawable(category, recipe, focuses)
			.ifPresent(layout -> holder.add(new TagRecipeWidget(layout)));
		// The legacy path has no slot positioning for this category, including when JEI declines a layout.
		ci.cancel();
	}
}
