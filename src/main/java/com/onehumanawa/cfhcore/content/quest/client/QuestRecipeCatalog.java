package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import com.onehumanawa.cfhcore.content.quest.client.QuestDropdown.Choice;

/** Read-only recipe choices for batch quest creation. */
public final class QuestRecipeCatalog {
	private QuestRecipeCatalog() {
	}

	/** Searchable server-synchronized recipes. Empty icons indicate recipes without a static output. */
	public static List<Choice> recipes(ClientLevel level) {
		var recipes = new ArrayList<>(level.getRecipeManager().getOrderedRecipes());
		recipes.sort(Comparator.comparing(RecipeHolder::id));
		List<Choice> choices = new ArrayList<>(recipes.size());
		for (var recipe : recipes) {
			ResourceLocation id = recipe.id();
			ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType());
			String key = id + " " + type;
			ItemStack icon = ItemStack.EMPTY;
			try {
				icon = recipe.value().getResultItem(level.registryAccess());
				if (!icon.isEmpty()) {
					key += " " + BuiltInRegistries.ITEM.getKey(icon.getItem()) + " " + icon.getHoverName().getString();
				}
			} catch (RuntimeException ignored) {
				// Some dynamic recipes require an input or a server context to produce an item.
				icon = ItemStack.EMPTY;
			}
			choices.add(new Choice(Component.literal(id.toString()), key, choices.size(), icon));
		}
		return choices;
	}

}
