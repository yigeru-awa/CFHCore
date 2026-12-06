package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;

@Mixin(AbstractSliderButton.class)
abstract class AbstractSliderButtonMixin extends AbstractWidget {
	@Shadow protected double value;
	@Shadow protected abstract ResourceLocation getSprite();
	@Shadow protected abstract ResourceLocation getHandleSprite();

	protected AbstractSliderButtonMixin(int x, int y, int width, int height, Component text) {
		super(x, y, width, height, text);
	}

	/** At AbstractSliderButton#renderWidget HEAD, draw the live stock slider without changing its input range. */
	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
	private void cfhcore$renderGauge(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		ResourceLocation track = getSprite();
		ResourceLocation handle = getHandleSprite();
		if (track.getNamespace().equals("minecraft") && handle.getNamespace().equals("minecraft")
				&& (track.getPath().equals("widget/slider") || track.getPath().equals("widget/slider_highlighted"))
				&& (handle.getPath().equals("widget/slider_handle") || handle.getPath().equals("widget/slider_handle_highlighted"))) {
			DSPButton.slider(graphics, this, value, alpha);
			ci.cancel();
		}
	}
}
