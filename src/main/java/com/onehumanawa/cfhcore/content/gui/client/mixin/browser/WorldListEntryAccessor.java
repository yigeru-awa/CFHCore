package com.onehumanawa.cfhcore.content.gui.client.mixin.browser;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.world.level.storage.LevelSummary;

/** Reuse the summary and validated favicon already loaded by the native world list entry. */
@Mixin(WorldSelectionList.WorldListEntry.class)
public interface WorldListEntryAccessor {
	@Accessor("summary") LevelSummary cfhcore$getSummary();
	@Accessor("icon") FaviconTexture cfhcore$getIcon();
}
