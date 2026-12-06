package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;

@Pseudo
@Mixin(targets = {"vectorwing.farmersdelight.client.gui.CookingPotScreen", "top.theillusivec4.curios.client.gui.CuriosScreen"}, remap = false)
abstract class PackContainerLabelMixin {
	/** At each installed screen's own renderLabels draw, replace the old gray-shell ink only. */
	@ModifyArg(method = "renderLabels", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"),
		index = 4, require = 0)
	private int cfhcore$contrast(int nativeColor) {
		return nativeColor == 0x404040 ? OrbitalStyle.TEXT : nativeColor;
	}
}
