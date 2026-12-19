package com.onehumanawa.cfhcore.content.gui.client.mixin.browser;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;

import com.onehumanawa.cfhcore.content.gui.client.menu.DSPCanvasScaler.Box;
import com.onehumanawa.cfhcore.content.gui.client.menu.DSPLoadWindow;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Mixin({ServerSelectionList.LANHeader.class, WorldSelectionList.LoadingHeader.class})
abstract class BrowserStatusHeaderMixin {
	/** In the noninteractive loading/scanning row's render, center native text and dots in the list, not the window. */
	@ModifyExpressionValue(method = "render",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/Screen;width:I"))
	private int cfhcore$listCenter(int width) {
		if (Minecraft.getInstance().screen instanceof DSPLoadWindow.Host owner && owner.cfhcore$browser().layout() != null) {
			Box list = owner.cfhcore$browser().layout().listBox();
			return 2 * list.x() + list.width();
		}
		return width;
	}
}
