package com.onehumanawa.cfhcore.content.processing.mixin;

import java.util.LinkedHashMap;
import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.google.gson.JsonElement;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;

import com.onehumanawa.cfhcore.content.processing.CampaignRecipes;

@Mixin(RecipeManager.class)
abstract class CampaignRecipesMixin {
	/** At RecipeManager.apply HEAD, filter the prepared map before the server builds its recipe indexes. */
	@ModifyVariable(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;"
		+ "Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("HEAD"), argsOnly = true)
	private Map<ResourceLocation, JsonElement> cfhcore$campaign(Map<ResourceLocation, JsonElement> source) {
		var recipes = new LinkedHashMap<>(source);
		recipes.values().removeIf(CampaignRecipes::discard);
		return recipes;
	}
}
