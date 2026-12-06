package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

import com.onehumanawa.cfhcore.content.interfaceui.client.CommandControls;

@Pseudo
@Mixin(targets = "xaero.map.gui.GuiTexturedButton", remap = false)
abstract class XaeroMapControlsMixin {
	/** At renderWidget HEAD, frame the existing map tool and keep its sprite, native focus and tooltip. */
	@Inject(method = "renderWidget", at = @At("HEAD"), require = 0)
	private void cfhcore$mapTool(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if ((Object) this instanceof AbstractWidget widget) {
			CommandControls.surface(graphics, widget.getX(), widget.getY(), 0, widget.getWidth(), widget.getHeight(),
				widget.active, widget.isHoveredOrFocused(), 1);
		}
	}
}
