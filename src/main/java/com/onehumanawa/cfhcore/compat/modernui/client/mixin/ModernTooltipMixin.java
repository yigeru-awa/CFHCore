package com.onehumanawa.cfhcore.compat.modernui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import com.onehumanawa.cfhcore.content.interfaceui.client.TooltipArtwork;

@Pseudo
@Mixin(targets = "icyllis.modernui.mc.TooltipRenderer", remap = false)
abstract class ModernTooltipMixin {
	/** At both background calls in drawTooltip, substitute only plain captions; retain item borders, pricing and scrolling. */
	@WrapOperation(method = "drawTooltip", at = {
		@At(value = "INVOKE", target = "Licyllis/modernui/mc/TooltipRenderer;drawRoundedBackground"
			+ "(Lnet/minecraft/client/gui/GuiGraphics;Lorg/joml/Matrix4f;FFIIZI)V"),
		@At(value = "INVOKE", target = "Licyllis/modernui/mc/TooltipRenderer;drawVanillaBackground"
			+ "(Lnet/minecraft/client/gui/GuiGraphics;Lorg/joml/Matrix4f;FFIIZI)V")
	}, require = 0)
	private void cfhcore$caption(@Coerce Object renderer, GuiGraphics graphics, Matrix4f pose, float x, float y, int width,
			int height, boolean titleGap, int titleHeight, Operation<Void> original, @Local(argsOnly = true) ItemStack stack) {
		if (stack.isEmpty() && !titleGap && width > 0 && height > 0) {
			// Modern UI has already translated the live pose for scrolling and tooltip depth.
			TooltipArtwork.caption(graphics, x, y, width, height, 0, 4);
		} else {
			original.call(renderer, graphics, pose, x, y, width, height, titleGap, titleHeight);
		}
	}
}
