package com.onehumanawa.cfhcore.compat.jei.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;
import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.precision.analysis.ReferenceDisk;
import com.onehumanawa.cfhcore.content.precision.optics.OpticalRecipe.Operation;
import com.onehumanawa.cfhcore.content.processing.RetiredItems;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

@JeiPlugin
public final class ProcessingPlugin implements IModPlugin {
	private final List<OpticalCategory> categories = new ArrayList<>();

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		categories.clear();
		for (var operation : Operation.values()) {
			var category = new OpticalCategory(operation, registration.getJeiHelpers().getGuiHelper());
			categories.add(category);
			registration.addRecipeCategories(category);
		}
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		for (var category : categories) {
			registration.addRecipeCatalysts(category.getRecipeType(), category.operation.machine());
		}
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		var level = Minecraft.getInstance().level;
		if (level != null) {
			for (var category : categories) {
				var recipes = level.getRecipeManager().getAllRecipesFor(category.operation.type);
				registration.addRecipes(category.getRecipeType(), recipes);
			}
		}
	}

	@Override
	public ResourceLocation getPluginUid() {
		return CFHCore.location("processing");
	}

	@Override
	public void registerItemSubtypes(ISubtypeRegistration registration) {
		registration.registerSubtypeInterpreter(CFHAllContentRegistries.REFERENCE_DISK.get(),
			new ISubtypeInterpreter<ItemStack>() {
				@Override
				public Object getSubtypeData(ItemStack stack, UidContext context) {
					return ReferenceDisk.metal(stack);
				}

				@Override
				@SuppressWarnings("deprecation") // JEI 19 still requires this abstract method.
				public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
					return ReferenceDisk.metal(stack).getSerializedName();
				}
			});
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime runtime) {
		var ingredients = runtime.getIngredientManager();
		var stacks = ingredients.getAllIngredients(VanillaTypes.ITEM_STACK).stream().filter(RetiredItems::blocked).toList();
		ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, stacks);
		runtime.getRecipeManager().hideRecipeCategory(RecipeTypes.BLASTING);
	}
}
