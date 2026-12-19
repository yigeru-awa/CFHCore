package com.onehumanawa.cfhcore.compat.emi.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.gui.client.artwork.RecipeChrome;

@Pseudo
@Mixin(targets = "dev.emi.emi.screen.widget.EmiSearchWidget", remap = false)
abstract class EmiSearchMixin {
	/** After EditBox.renderWidget in EmiSearchWidget.renderWidget, leave the cursor and highlight border native. */
	@Inject(method = "renderWidget", require = 0, at = @At(value = "INVOKE", shift = At.Shift.AFTER, target =
		"Lnet/minecraft/client/gui/components/EditBox;renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
	private void cfhcore$search(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		EditBox field = (EditBox) (Object) this;
		if (field.isBordered() && field.isVisible() && field.getWidth() >= 20) {
			boolean icon = !field.isFocused() && field.getValue().isEmpty()
				&& Minecraft.getInstance().font.width(Component.translatable("emi.search")) + 24 <= field.getWidth();
			RecipeChrome.search(graphics, field.getX(), field.getY(), field.getWidth(), field.getHeight(),
				field.isFocused(), icon);
		}
	}
}
