package com.onehumanawa.cfhcore.content.recipeworkbench.client;

import java.util.ArrayList;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.RecipeWorkbenchScreen;
import com.onehumanawa.cfhcore.net.RecipeWorkbenchNetwork;

/** Receives workbench replies on the client thread, without keeping a closed screen alive. */
public final class RecipeWorkbenchClient implements RecipeWorkbenchNetwork.ClientReceiver {
	@Override
	public void open() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level != null) {
			minecraft.setScreen(new RecipeWorkbenchScreen());
		}
	}

	@Override
	public void delta(RecipeHolder<?> recipe) {
		Minecraft minecraft = Minecraft.getInstance();
		var connection = minecraft.getConnection();
		if (connection == null || minecraft.player == null || minecraft.level == null) return;
		var manager = connection.getRecipeManager();
		var recipes = new ArrayList<>(manager.getOrderedRecipes());
		var previous = manager.byKey(recipe.id());
		if (previous.isPresent()) recipes.set(recipes.indexOf(previous.get()), recipe);
		else recipes.add(recipe);
		// Use the vanilla client handler locally; this rebuilds search and fires NeoForge's viewer update event.
		connection.handleUpdateRecipes(new ClientboundUpdateRecipesPacket(recipes));
		var book = minecraft.player.getRecipeBook();
		book.getCollections().forEach(collection -> collection.updateKnownRecipes(book));
		if (minecraft.screen instanceof RecipeUpdateListener screen) screen.recipesUpdated();
	}

	@Override
	public void template(ResourceLocation id, String json, Component error) {
		if (Minecraft.getInstance().screen instanceof RecipeWorkbenchScreen screen) {
			screen.template(id, json, error);
		}
	}

	@Override
	public void result(boolean success, Component message) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.screen instanceof RecipeWorkbenchScreen screen) {
			screen.saveResult(success, message);
		} else if (minecraft.player != null) {
			minecraft.player.displayClientMessage(message, false);
		}
	}

}
