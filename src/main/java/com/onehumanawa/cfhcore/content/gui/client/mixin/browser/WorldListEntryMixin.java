package com.onehumanawa.cfhcore.content.gui.client.mixin.browser;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.content.gui.client.menu.WorldEntryArtwork;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(WorldSelectionList.WorldListEntry.class)
abstract class WorldListEntryMixin {
	/** At the two String draws in render, tint the name and date without changing native text or coordinates. */
	@ModifyArg(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;"
			+ "Ljava/lang/String;IIIZ)I"), index = 4)
	private int cfhcore$worldNameAndDate(int color) {
		return WorldEntryArtwork.textColor(color);
	}

	/** At the info Component draw in render, keep all style attributes and tint only the default glyph color. */
	@ModifyArg(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;"
			+ "Lnet/minecraft/network/chat/Component;IIIZ)I"),
		index = 4)
	private int cfhcore$worldDetails(int color) {
		return WorldEntryArtwork.textColor(color);
	}

	/** At the favicon blit in render, inset only its artwork; native clicks and overlay anchors stay unchanged. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIFFIIII)V"))
	private void cfhcore$frameWorld(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v,
			int width, int height, int textureWidth, int textureHeight, Operation<Void> original) {
		if (!WorldEntryArtwork.placeholder(graphics, id, x, y, width, height)) {
			if (width == 32 && height == 32 && u == 0 && v == 0) {
				int inset = WorldEntryArtwork.thumbnailInset();
				int size = WorldEntryArtwork.thumbnailSize();
				graphics.blit(id, x + inset, y + inset, size, size, 0, 0, textureWidth, textureHeight, textureWidth, textureHeight);
			} else {
				original.call(graphics, id, x, y, u, v, width, height, textureWidth, textureHeight);
			}
		}
	}

	/** At the sole fill in render, soften the existing hover and touchscreen scrim. */
	@WrapOperation(method = "render",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"))
	private void cfhcore$worldOverlayScrim(GuiGraphics graphics, int left, int top, int right, int bottom, int color,
			Operation<Void> original) {
		if (!WorldEntryArtwork.scrim(graphics, left, top, right, bottom, color)) {
			original.call(graphics, left, top, right, bottom, color);
		}
	}

	/** At the overlay blits in render, vectorize each sprite selected by the native compatibility branches. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
	private void cfhcore$worldOverlay(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height,
			Operation<Void> original) {
		if (!WorldEntryArtwork.overlay(graphics, id, x, y, width, height)) {
			original.call(graphics, id, x, y, width, height);
		}
	}

	/** At the sprite blit in renderExperimentalWarning, change only the badge; the native tooltip runs afterward. */
	@WrapOperation(method = "renderExperimentalWarning(Lnet/minecraft/client/gui/GuiGraphics;IIII)V",
		at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIFFIIII)V"))
	private void cfhcore$worldLifecycleBadge(GuiGraphics graphics, ResourceLocation id, int x, int y, float u, float v,
			int width, int height, int textureWidth, int textureHeight, Operation<Void> original) {
		if (!WorldEntryArtwork.experimental(graphics, id, x, y, width, height)) {
			original.call(graphics, id, x, y, u, v, width, height, textureWidth, textureHeight);
		}
	}
}
