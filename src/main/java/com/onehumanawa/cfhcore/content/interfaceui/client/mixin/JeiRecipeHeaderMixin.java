package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;

import com.onehumanawa.cfhcore.content.interfaceui.client.RecipeChrome;

@Pseudo
@Mixin(targets = "mezz.jei.gui.recipes.RecipesGui", remap = false)
abstract class JeiRecipeHeaderMixin {
	/** At the first fill in RecipesGui.render, use only the title's reserved 14-pixel side margins. */
	@WrapOperation(method = "render", require = 0, at = @At(value = "INVOKE", ordinal = 0, target =
		"Lnet/minecraft/client/gui/GuiGraphics;fill(Lnet/minecraft/client/renderer/RenderType;IIIII)V"))
	private void cfhcore$title(GuiGraphics graphics, RenderType type, int left, int top, int right, int bottom,
			int color, Operation<Void> original) {
		int width = right - left;
		if (width >= 28 && bottom - top == 13) {
			RecipeChrome.title(graphics, left, top, width, 13, width - 28);
		} else {
			original.call(graphics, type, left, top, right, bottom, color);
		}
	}
}
