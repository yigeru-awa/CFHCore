package com.onehumanawa.cfhcore.content.recipeworkbench.storage.mixin;

import java.util.Map;

import com.google.gson.JsonElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;

import net.neoforged.neoforge.resource.ContextAwareReloadListener;

import com.onehumanawa.cfhcore.content.recipeworkbench.storage.RecipeStore;

/** Shares the target's NeoForge reload context while it is still populated. */
@Mixin(RecipeManager.class)
abstract class RecipeManagerMixin extends ContextAwareReloadListener {
	/** At RecipeManager.apply(Map, ResourceManager, ProfilerFiller) TAIL, layer only unclaimed workbench IDs. */
	@Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;"
		+ "Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("TAIL"))
	private void cfhcore$loadWorkbench(Map<ResourceLocation, JsonElement> recipes, ResourceManager resources,
			ProfilerFiller profiler, CallbackInfo ci) {
		RecipeStore.overlay((RecipeManager) (Object) this, resources, makeConditionalOps());
	}
}
