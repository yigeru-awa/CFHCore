package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPMainMenuButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPStyle;

@Mixin(TabButton.class)
abstract class MenuTabButtonMixin extends AbstractWidget {
	@Shadow public abstract boolean isSelected();
	@Unique private final DSPMainMenuButton cfhcore$motion = new DSPMainMenuButton();

	protected MenuTabButtonMixin(int x, int y, int width, int height, Component message) {
		super(x, y, width, height, message);
	}

	/** At TabButton#renderWidget HEAD, replace the textured tab only in the native world-creation dialog. */
	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
	private void cfhcore$drawMenuTab(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (Minecraft.getInstance().screen instanceof CreateWorldScreen) {
			boolean selected = isSelected();
			DSPButton.draw(g, this, selected ? DSPButton.Skin.SELECTED_TAB : DSPButton.Skin.TAB, cfhcore$motion, alpha, false);
			g.fill(getX(), getBottom() - (selected ? 2 : 1), getRight(), getBottom(),
				DSPStyle.fade(selected ? DSPStyle.TEXT : DSPStyle.TAB_RULE, alpha));
			ci.cancel();
		}
	}
}
