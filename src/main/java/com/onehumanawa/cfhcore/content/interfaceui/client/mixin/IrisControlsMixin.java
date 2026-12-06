package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;

import com.onehumanawa.cfhcore.content.interfaceui.client.CommandControls;
import com.onehumanawa.cfhcore.content.interfaceui.client.PackArtwork;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.gui.GuiUtil", remap = false)
abstract class IrisControlsMixin {
	/** At drawButton HEAD, replace the four tiled pieces while preserving caller labels and hover state. */
	@Inject(method = "drawButton", at = @At("HEAD"), cancellable = true, require = 0)
	private static void cfhcore$shaderButton(GuiGraphics graphics, int x, int y, int w, int h,
			boolean hovered, boolean disabled, CallbackInfo ci) {
		CommandControls.surface(graphics, x, y, 0, w, h, !disabled, hovered, 1);
		ci.cancel();
	}

	/** At drawPanel HEAD, replace only the shader menu's decorative information frame. */
	@Inject(method = "drawPanel", at = @At("HEAD"), cancellable = true, require = 0)
	private static void cfhcore$shaderPanel(GuiGraphics graphics, int x, int y, int w, int h, CallbackInfo ci) {
		PackArtwork.plate(graphics, x, y, 0, w, h, false, false);
		ci.cancel();
	}
}
