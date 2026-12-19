package com.onehumanawa.cfhcore.compat.emi.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.gui.client.artwork.RecipeChrome;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Pseudo
@Mixin(targets = "dev.emi.emi.screen.RecipeScreen", remap = false)
abstract class EmiRecipeHeaderMixin {
	/** At the first centered label in RecipeScreen.render, frame the already-truncated category name. */
	@WrapOperation(method = "render", require = 0, at = @At(value = "INVOKE", ordinal = 0, target =
		"Ldev/emi/emi/runtime/EmiDrawContext;drawCenteredTextWithShadow(Lnet/minecraft/network/chat/Component;III)V"))
	private void cfhcore$title(@Coerce Object context, Component text, int x, int y, int color,
			Operation<Void> original) {
		if (context instanceof EmiGuiContextAccessor draw && this instanceof EmiRecipeScreenAccessor screen) {
			int width = screen.cfhcore$minimumWidth() - 38;
			int textWidth = Minecraft.getInstance().font.width(text);
			RecipeChrome.title(draw.cfhcore$raw(), x - (width + 1) / 2, y - 2, width, 12, textWidth);
		}
		original.call(context, text, x, y, color);
	}

	/** At the second centered label in RecipeScreen.render, retain EMI's narrow and nonstandard page fallbacks. */
	@WrapOperation(method = "render", require = 0, at = @At(value = "INVOKE", ordinal = 1, target =
		"Ldev/emi/emi/runtime/EmiDrawContext;drawCenteredTextWithShadow(Lnet/minecraft/network/chat/Component;III)V"))
	private void cfhcore$page(@Coerce Object context, Component text, int x, int y, int color, Operation<Void> original) {
		if (context instanceof EmiGuiContextAccessor draw && this instanceof EmiRecipeScreenAccessor screen
				&& RecipeChrome.emiPage(draw.cfhcore$raw(), x, y, screen.cfhcore$minimumWidth() - 38, text, false)) {
			return;
		}
		original.call(context, text, x, y, color);
	}
}
