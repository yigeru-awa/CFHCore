package com.onehumanawa.cfhcore.content.gui.client.mixin.transition;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.gui.client.menu.WorldTransitionArtwork;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(ReceivingLevelScreen.class)
abstract class ReceivingLevelScreenMixin extends Screen {
	@Shadow @Final private ReceivingLevelScreen.Reason reason;

	protected ReceivingLevelScreenMixin(Component title) {
		super(title);
	}

	/** At renderBackground HEAD, replace the ordinary loading background but keep portal effects. */
	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void cfhcore$terrainBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (((Screen) this).getClass() == ReceivingLevelScreen.class && reason == ReceivingLevelScreen.Reason.OTHER) {
			WorldTransitionArtwork.backdrop(graphics, width, height);
			ci.cancel();
		}
	}

	/** At the native terrain message blit, draw the same notice in a panel without changing timeout or narration. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString"
		+ "(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
	private void cfhcore$terrainLabel(GuiGraphics graphics, Font font, Component message,
			int x, int y, int color, Operation<Void> original) {
		if (((Screen) this).getClass() == ReceivingLevelScreen.class) {
			WorldTransitionArtwork.progress(graphics, font, width, height, message, null, -1,
				Util.getMillis(), minecraft.options.panoramaSpeed().get());
		} else {
			original.call(graphics, font, message, x, y, color);
		}
	}
}
