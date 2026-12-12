package com.onehumanawa.cfhcore.compat.emi.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.RecipeChrome;

@Pseudo
@Mixin(targets = "dev.emi.emi.screen.EmiScreenManager$SidebarPanel", remap = false)
abstract class EmiSidebarMixin {
	/** At SidebarPanel.drawHeader's label, keep the compact counter inside EMI's measured text area. */
	@WrapOperation(method = "drawHeader", require = 0, at = @At(value = "INVOKE", target =
		"Ldev/emi/emi/runtime/EmiDrawContext;drawCenteredText(Lnet/minecraft/network/chat/Component;II)V"))
	private void cfhcore$counter(@Coerce Object context, Component text, int x, int y, Operation<Void> original) {
		if (context instanceof EmiGuiContextAccessor draw
				&& RecipeChrome.emiPage(draw.cfhcore$raw(), x, y, Minecraft.getInstance().font.width(text), text, true)) {
			return;
		}
		original.call(context, text, x, y);
	}

	/** At the track fill in SidebarPanel.drawHeader, increase contrast over the transparent theme. */
	@ModifyArg(method = "drawHeader", index = 4, require = 0, at = @At(value = "INVOKE", target =
		"Ldev/emi/emi/runtime/EmiDrawContext;fill(IIIII)V"))
	private int cfhcore$track(int color) {
		return DSPStyle.PANEL;
	}

	/** At drawScroll in SidebarPanel.drawHeader, preserve native marker size and position. */
	@ModifyArg(method = "drawHeader", index = 7, require = 0, at = @At(value = "INVOKE", target =
		"Ldev/emi/emi/EmiRenderHelper;drawScroll(Ldev/emi/emi/runtime/EmiDrawContext;IIIIIII)V"))
	private int cfhcore$marker(int color) {
		return DSPStyle.SIGNAL;
	}
}
