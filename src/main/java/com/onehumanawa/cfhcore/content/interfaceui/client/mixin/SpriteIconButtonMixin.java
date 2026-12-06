package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.content.interfaceui.client.CommandControls;

@Mixin({SpriteIconButton.CenteredIcon.class, SpriteIconButton.TextAndIcon.class})
abstract class SpriteIconButtonMixin extends AbstractWidget {
	protected SpriteIconButtonMixin(int x, int y, int width, int height, Component text) {
		super(x, y, width, height, text);
	}

	/** At both SpriteIconButton variants' renderWidget sprite call, replace only common utility symbols. */
	@WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
	private void cfhcore$drawUtility(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height,
			Operation<Void> original) {
		if (!CommandControls.utilityIcon(graphics, sprite, x, y, width, height, alpha)) {
			original.call(graphics, sprite, x, y, width, height);
		}
	}
}
