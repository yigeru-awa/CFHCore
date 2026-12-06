package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import com.onehumanawa.cfhcore.content.interfaceui.client.inventory.StorageGlass;

@Mixin(InventoryScreen.class)
abstract class PlayerStorageHeaderMixin {
	/** At InventoryScreen#hasClickedOutside RETURN, exclude only the visible extension above the original window. */
	@ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
	private boolean cfhcore$protectHeader(boolean outside, double mouseX, double mouseY, int left, int top, int button) {
		InventoryScreen screen = (InventoryScreen) (Object) this;
		return outside && (screen.getClass() != InventoryScreen.class || !StorageGlass.inHeader(left, top, screen.getXSize(), mouseX, mouseY));
	}
}
