package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;

import com.onehumanawa.cfhcore.content.interfaceui.client.CreateRecipeArtwork;

import com.simibubi.create.content.processing.basin.BasinRecipe;

@Pseudo
@Mixin(targets = "com.simibubi.create.compat.jei.category.MixingCategory", remap = false)
abstract class CreateMixingLabelsMixin {
	/** At MixingCategory.draw HEAD, label the slot columns. Create owns both AnimatedKinetics draws and their poses. */
	@Inject(method = "draw(Lcom/simibubi/create/content/processing/basin/BasinRecipe;"
		+ "Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/client/gui/GuiGraphics;DD)V",
		at = @At("HEAD"), require = 0)
	private void cfhcore$labels(BasinRecipe recipe, @Coerce Object slots, GuiGraphics graphics,
			double mouseX, double mouseY, CallbackInfo ci) {
		int inputs = recipe.getIngredients().size() + recipe.getFluidIngredients().size();
		int outputs = recipe.getRollableResults().size() + recipe.getFluidResults().size();
		CreateRecipeArtwork.mixingLabels(graphics, inputs, outputs);
	}
}
