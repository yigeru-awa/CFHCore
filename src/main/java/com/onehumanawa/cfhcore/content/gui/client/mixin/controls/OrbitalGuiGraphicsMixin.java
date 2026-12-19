package com.onehumanawa.cfhcore.content.gui.client.mixin.controls;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.content.gui.client.artwork.OrbitalArtwork;
import com.onehumanawa.cfhcore.content.gui.client.artwork.PackArtwork;
import com.onehumanawa.cfhcore.content.gui.client.inventory.InventoryArtwork;

@Mixin(GuiGraphics.class)
abstract class OrbitalGuiGraphicsMixin {
	/** Before the terminal whole-sprite lookup, draw known chrome at the exact native position and depth. */
	@Inject(method = "blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIII)V", at = @At("HEAD"), cancellable = true)
	private void cfhcore$drawSprite(ResourceLocation sprite, int x, int y, int z, int width, int height, CallbackInfo ci) {
		if (OrbitalArtwork.sprite((GuiGraphics) (Object) this, sprite, x, y, z, width, height, false)) {
			ci.cancel();
		}
	}

	/** Before the cropped sprite lookup, skip replaced furnace gauges and preserve HUD progress dimensions. */
	@Inject(method = "blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIIIIIII)V",
		at = @At("HEAD"), cancellable = true)
	private void cfhcore$drawCropped(ResourceLocation sprite, int sourceWidth, int sourceHeight, int u, int v,
			int x, int y, int z, int width, int height, CallbackInfo ci) {
		if (InventoryArtwork.furnaceOverlay(sprite)
				|| OrbitalArtwork.sprite((GuiGraphics) (Object) this, sprite, x, y, z, width, height, true)) {
			ci.cancel();
		}
	}

	/** At the resolved nine-slice draw, replace only declared compatibility sprites before they are split into tiles. */
	@Inject(method = "blitNineSlicedSprite", at = @At("HEAD"), cancellable = true)
	private void cfhcore$drawPackNineSlice(TextureAtlasSprite sprite, GuiSpriteScaling.NineSlice scaling, int x, int y,
			int z, int width, int height, CallbackInfo ci) {
		if (PackArtwork.atlas((GuiGraphics) (Object) this, sprite.contents().name(), x, y, z, width, height)) {
			ci.cancel();
		}
	}

	/** At the resolved stretch draw, use the native progress crop for known recipe sprites only. */
	@Inject(method = "blitSprite(Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;IIIIIIIII)V",
		at = @At("HEAD"), cancellable = true)
	private void cfhcore$drawPackStretch(TextureAtlasSprite sprite, int sourceWidth, int sourceHeight, int u, int v,
			int x, int y, int z, int width, int height, CallbackInfo ci) {
		GuiGraphics graphics = (GuiGraphics) (Object) this;
		ResourceLocation id = sprite.contents().name();
		if (PackArtwork.croppedSprite(graphics, id, x, y, z, width, height, sourceWidth, sourceHeight, u, v)
				|| u == 0 && v == 0 && width == sourceWidth && height == sourceHeight
					&& PackArtwork.atlas(graphics, id, x, y, z, width, height)) {
			ci.cancel();
		}
	}

	/** At the resolved whole sprite draw, replace known third-party chrome without touching item textures. */
	@Inject(method = "blitSprite(Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;IIIII)V",
		at = @At("HEAD"), cancellable = true)
	private void cfhcore$drawPackSprite(TextureAtlasSprite sprite, int x, int y, int z,
			int width, int height, CallbackInfo ci) {
		if (PackArtwork.atlas((GuiGraphics) (Object) this, sprite.contents().name(), x, y, z, width, height)) {
			ci.cancel();
		}
	}

	/** At direct GUI blits, dispatch exact IDs or verified atlas crops, excluding content and unknown textures. */
	@Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V",
		at = @At("HEAD"), cancellable = true)
	private void cfhcore$drawBackground(ResourceLocation texture, int left, int right, int top, int bottom, int z,
			float u0, float u1, float v0, float v1, CallbackInfo ci) {
		GuiGraphics graphics = (GuiGraphics) (Object) this;
		if (InventoryArtwork.shell(graphics, texture, left, top, z, right - left, bottom - top, u0, v0)
				|| OrbitalArtwork.background(graphics, texture, left, top, z, right - left, bottom - top, u0, v0, u1, v1)
				|| PackArtwork.direct(graphics, texture, left, top, z, right - left, bottom - top, u0, v0, u1, v1)) {
			ci.cancel();
		}
	}
}
