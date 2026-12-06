package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.client.gui.GuiGraphics;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.PackArtwork;

@Pseudo
@Mixin(targets = "me.shedaniel.clothconfig2.gui.ClothConfigScreen", remap = false)
abstract class ClothConfigChromeMixin {
	/** At render's three gradients, style the backdrop under the tabs and the search badge, not list content. */
	@Redirect(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;fillGradient(IIIIII)V"), require = 0)
	private void cfhcore$configControls(GuiGraphics graphics, int x, int y, int right, int bottom, int topColor, int bottomColor) {
		if (topColor == 0x68000000 && bottomColor == topColor) {
			if (x == 8 && y == 9) {
				PackArtwork.plate(graphics, x, y, 0, right - x, bottom - y, true, false);
			} else {
				graphics.fillGradient(x, y, right, bottom, 0xB0000000 | (OrbitalStyle.INSET & 0xFFFFFF),
					0xC8000000 | (OrbitalStyle.VOID & 0xFFFFFF));
			}
		} else {
			graphics.fillGradient(x, y, right, bottom, topColor, bottomColor);
		}
	}
}
