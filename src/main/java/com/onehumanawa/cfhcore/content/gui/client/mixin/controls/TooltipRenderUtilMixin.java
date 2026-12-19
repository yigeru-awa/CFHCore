package com.onehumanawa.cfhcore.content.gui.client.mixin.controls;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;

import com.onehumanawa.cfhcore.content.gui.client.artwork.TooltipArtwork;

@Mixin(TooltipRenderUtil.class)
abstract class TooltipRenderUtilMixin {
	/** At renderTooltipBackground HEAD, replace only the default color-aware background; keep custom event colors. */
	@Inject(method = "renderTooltipBackground(Lnet/minecraft/client/gui/GuiGraphics;IIIIIIIII)V",
		at = @At("HEAD"), cancellable = true)
	private static void cfhcore$tooltipPanel(GuiGraphics graphics, int x, int y, int w, int h, int z, int top, int bottom,
			int rimTop, int rimBottom, CallbackInfo ci) {
		if (w > 0 && h > 0 && top == 0xF0100010 && bottom == 0xF0100010 && rimTop == 0x505000FF && rimBottom == 0x5028007F) {
			TooltipArtwork.caption(graphics, x, y, w, h, z, 3);
			ci.cancel();
		}
	}
}
