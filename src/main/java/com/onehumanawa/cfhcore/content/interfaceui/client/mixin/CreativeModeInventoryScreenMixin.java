package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.inventory.InventoryArtwork;
import com.onehumanawa.cfhcore.content.interfaceui.client.inventory.StorageGlass;

@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeModeInventoryScreenMixin {
	@Shadow private static CreativeModeTab selectedTab;

	/** At the native tab label lookup, leave mod-owned tab colors intact. */
	@WrapOperation(method = "renderLabels", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/world/item/CreativeModeTab;getLabelColor()I"))
	private int cfhcore$creativeLabel(CreativeModeTab tab, Operation<Integer> original) {
		return InventoryArtwork.isCreativeShell(tab.getBackgroundTexture()) ? OrbitalStyle.TEXT : original.call(tab);
	}

	/** Under the real EditBox in renderBg, size its inset to the current tab's search width rather than the default. */
	@WrapOperation(method = "renderBg", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/components/EditBox;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
	private void cfhcore$searchWell(EditBox box, GuiGraphics graphics, int mx, int my, float tick, Operation<Void> original) {
		if (box.isVisible() && InventoryArtwork.isCreativeShell(selectedTab.getBackgroundTexture())) {
			StorageGlass.search(graphics, box.getX(), box.getY(), box.getWidth(), box.getHeight());
		}
		original.call(box, graphics, mx, my, tick);
	}
}
