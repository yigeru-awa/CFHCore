package com.onehumanawa.cfhcore.content.gui.client.mixin.transition;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.StoringChunkProgressListener;

import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import com.onehumanawa.cfhcore.content.gui.client.menu.WorldTransitionArtwork;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(LevelLoadingScreen.class)
abstract class LevelLoadingScreenMixin extends Screen {
	protected LevelLoadingScreenMixin(Component title) {
		super(title);
	}

	/** Override the inherited background pass, retaining the background event emitted on NeoForge 21.1. */
	@SuppressWarnings("removal")
	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		if (WorldTransitionArtwork.Frame.fit(width, height) == null) {
			super.renderBackground(graphics, mouseX, mouseY, delta);
			return;
		}
		WorldTransitionArtwork.backdrop(graphics, width, height);
		NeoForge.EVENT_BUS.post(new ScreenEvent.BackgroundRendered(this, graphics));
	}

	/** At LevelLoadingScreen#render's chunk-map draw, use the supplied listener for both the map and progress fill. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/screens/LevelLoadingScreen;renderChunks"
			+ "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/server/level/progress/StoringChunkProgressListener;IIII)V"))
	private void cfhcore$drawChunkInstrument(GuiGraphics graphics, StoringChunkProgressListener listener, int x, int y,
			int unitSize, int gap, Operation<Void> original) {
		WorldTransitionArtwork.Frame frame = WorldTransitionArtwork.Frame.fit(width, height);
		if (frame == null) {
			original.call(graphics, listener, x, y, unitSize, gap);
		} else {
			WorldTransitionArtwork.loading(graphics, frame, listener);
		}
	}

	/** At LevelLoadingScreen#render's centered-label draw, keep the native percentage and relocate it to the panel. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;"
			+ "Lnet/minecraft/network/chat/Component;III)V"))
	private void cfhcore$drawNativeProgress(GuiGraphics graphics, Font font, Component progress, int x, int y, int color,
			Operation<Void> original) {
		WorldTransitionArtwork.Frame frame = WorldTransitionArtwork.Frame.fit(width, height);
		if (frame == null) {
			original.call(graphics, font, progress, x, y, color);
		} else {
			WorldTransitionArtwork.loadingText(graphics, font, frame, progress);
		}
	}
}
