package com.onehumanawa.cfhcore.content.gui.client.mixin.browser;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;

/** Reuse the native validated icon, including its missing-image fallback, without another server query. */
@Mixin(ServerSelectionList.OnlineServerEntry.class)
public interface OnlineServerEntryAccessor {
	@Accessor("icon") FaviconTexture cfhcore$getIcon();
}
