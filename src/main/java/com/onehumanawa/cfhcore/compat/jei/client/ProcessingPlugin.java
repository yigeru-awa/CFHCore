package com.onehumanawa.cfhcore.compat.jei.client;

import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.processing.RetiredItems;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;

@JeiPlugin
public final class ProcessingPlugin implements IModPlugin {
	@Override
	public ResourceLocation getPluginUid() {
		return CFHCore.location("processing");
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime runtime) {
		var ingredients = runtime.getIngredientManager();
		var stacks = ingredients.getAllIngredients(VanillaTypes.ITEM_STACK).stream().filter(RetiredItems::blocked).toList();
		ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, stacks);
		runtime.getRecipeManager().hideRecipeCategory(RecipeTypes.BLASTING);
	}
}
