package com.onehumanawa.cfhcore.content.gui.client.mixin.browser;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;

import com.onehumanawa.cfhcore.content.gui.client.menu.DSPLoadWindow;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

@Mixin({ServerSelectionList.class, WorldSelectionList.class})
abstract class BrowserRowWidthMixin {
	/** At getRowWidth RETURN, reserve the native scrollbar gutter on compact load windows. */
	@ModifyReturnValue(method = "getRowWidth", at = @At("RETURN"))
	private int cfhcore$fitRow(int width) {
		if (Minecraft.getInstance().screen instanceof DSPLoadWindow.Host owner && owner.cfhcore$browser().layout() != null) {
			return Math.min(width, owner.cfhcore$browser().layout().listBox().width() - 32);
		}
		return width;
	}
}
