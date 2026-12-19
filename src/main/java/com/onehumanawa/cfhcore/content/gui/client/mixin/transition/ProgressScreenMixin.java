package com.onehumanawa.cfhcore.content.gui.client.mixin.transition;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.gui.client.menu.WorldTransitionArtwork;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(ProgressScreen.class)
abstract class ProgressScreenMixin extends Screen {
	@Shadow private Component header;
	@Shadow private Component stage;
	@Shadow private int progress;
	@Shadow private boolean stop;

	protected ProgressScreenMixin(Component title) {
		super(title);
	}

	/** At the native label calls in render, move stock progress text to the transition panel below. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString"
		+ "(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
	private void cfhcore$moveLabels(GuiGraphics graphics, Font font, Component message,
			int x, int y, int color, Operation<Void> original) {
		if (((Screen) this).getClass() != ProgressScreen.class) {
			original.call(graphics, font, message, x, y, color);
		}
	}

	/** After native render, draw the real stage and progress without interfering with stop or screen changes. */
	@Inject(method = "render", at = @At("TAIL"))
	private void cfhcore$drawProgress(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (!stop && ((Screen) this).getClass() == ProgressScreen.class) {
			Component detail = stage != null && progress > 0 ? stage.copy().append(" " + progress + "%") : stage;
			WorldTransitionArtwork.progress(graphics, font, width, height, header, detail, stage == null ? -1 : progress,
				Util.getMillis(), minecraft.options.panoramaSpeed().get());
		}
	}
}
