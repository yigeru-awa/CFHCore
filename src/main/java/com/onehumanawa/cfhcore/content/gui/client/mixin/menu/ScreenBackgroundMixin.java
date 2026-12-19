package com.onehumanawa.cfhcore.content.gui.client.mixin.menu;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;

import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.menu.DSPRoot;
import com.onehumanawa.cfhcore.content.gui.client.menu.DSPWindow;
import com.onehumanawa.cfhcore.content.gui.client.menu.WorldTransitionArtwork;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(Screen.class)
abstract class ScreenBackgroundMixin {
	/** Replace the backdrop in Screen#renderBackground at the material pass and preserve the NeoForge event. */
	@WrapOperation(method = "renderBackground", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/screens/Screen;renderMenuBackground(Lnet/minecraft/client/gui/GuiGraphics;)V"))
	private void cfhcore$windowBackdrop(Screen screen, GuiGraphics graphics, Operation<Void> original) {
		if (screen.getClass() == ProgressScreen.class) {
			WorldTransitionArtwork.backdrop(graphics, screen.width, screen.height);
		} else if (!(screen instanceof DSPRoot) && DSPRoot.isDetailWindow(screen)) {
			DSPWindow.backdrop(graphics, screen.width, screen.height);
		} else {
			original.call(screen, graphics);
		}
	}

	/** In renderTransparentBackground, change the first gradient color without replacing ModernUI's fill redirect. */
	@ModifyConstant(method = "renderTransparentBackground", constant = @Constant(intValue = 0xC0101010))
	private int cfhcore$veilStart(int original) {
		return DSPStyle.INSET & 0xFFFFFF | 0xB8000000;
	}

	/** In renderTransparentBackground, change the second gradient color before the native (or delegated) fill. */
	@ModifyConstant(method = "renderTransparentBackground", constant = @Constant(intValue = 0xD0101010))
	private int cfhcore$veilEnd(int original) {
		return DSPStyle.VOID & 0xFFFFFF | 0xE5000000;
	}
}
