package com.onehumanawa.cfhcore.content.gui.client.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.client.gui.GuiGraphics;

import com.onehumanawa.cfhcore.content.gui.client.CommandControls;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gui.widgets.FlatButtonWidget", remap = false)
abstract class SodiumControlsMixin {
	@Shadow private boolean enabled;

	/** In render, replace only Sodium's first rectangle. Keep its label, selection bar and keyboard focus frame. */
	@Redirect(method = "render", at = @At(value = "INVOKE", ordinal = 0, target =
		"Lnet/caffeinemc/mods/sodium/client/gui/widgets/FlatButtonWidget;drawRect("
			+ "Lnet/minecraft/client/gui/GuiGraphics;IIIII)V"),
		require = 0)
	private void cfhcore$commandSurface(@Coerce Object widget, GuiGraphics graphics,
			int x, int y, int right, int bottom, int color,
			GuiGraphics renderGraphics, int mouseX, int mouseY, float delta) {
		boolean hovered = mouseX >= x && mouseX < right && mouseY >= y && mouseY < bottom;
		CommandControls.surface(graphics, x, y, 0, right - x, bottom - y, enabled, hovered, 1);
	}
}
