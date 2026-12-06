package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.inventory.InventoryArtwork;

@Mixin({InventoryScreen.class, MerchantScreen.class})
abstract class InventoryScreenMixin {
	/** Recolors the explicit label overrides on inventory and merchant screens. */
	@ModifyArg(method = "renderLabels", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;drawString("
			+ "Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"), index = 4)
	private int cfhcore$label(int original) {
		Object self = this;
		return self instanceof AbstractContainerScreen<?> screen
			&& InventoryArtwork.usesShell(screen) ? OrbitalStyle.TEXT : original;
	}
}
