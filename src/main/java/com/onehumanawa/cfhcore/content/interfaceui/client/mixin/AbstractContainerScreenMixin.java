package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.inventory.InventoryArtwork;
import com.onehumanawa.cfhcore.content.interfaceui.client.inventory.StorageGlass;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
	/** Scope the stock shell interception to the call to renderBg inside renderBackground. */
	@WrapOperation(method = "renderBackground", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V"))
	private void cfhcore$paintShell(AbstractContainerScreen<?> screen, GuiGraphics graphics, float partialTick, int mouseX,
			int mouseY, Operation<Void> original) {
		InventoryArtwork.background(screen, () -> original.call(screen, graphics, partialTick, mouseX, mouseY));
	}

	/** At the native per-slot highlight call, tint only the default cursor on an owned container shell. */
	@ModifyArg(method = "renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;IIF)V",
		at = @At(value = "INVOKE", target =
			"Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;IIII)V"), index = 4)
	private int cfhcore$storageCursor(int color) {
		return color == 0x80FFFFFF && InventoryArtwork.usesShell((AbstractContainerScreen<?>) (Object) this)
			? StorageGlass.CURSOR : color;
	}

	/** Retain native label positions and components; improve contrast on the procedural panel. */
	@ModifyArg(method = "renderLabels", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;drawString("
			+ "Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"), index = 4)
	private int cfhcore$inventoryLabel(int original) {
		return InventoryArtwork.usesShell((AbstractContainerScreen<?>) (Object) this) ? OrbitalStyle.TEXT : original;
	}
}
