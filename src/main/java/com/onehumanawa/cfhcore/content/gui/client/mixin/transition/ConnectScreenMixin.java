package com.onehumanawa.cfhcore.content.gui.client.mixin.transition;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import com.onehumanawa.cfhcore.content.gui.client.menu.WorldTransitionArtwork;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(ConnectScreen.class)
abstract class ConnectScreenMixin extends Screen {
	protected ConnectScreenMixin(Component title) {
		super(title);
	}

	/** Override the inherited background pass, retaining the background event emitted on NeoForge 21.1. */
	@SuppressWarnings("removal")
	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		WorldTransitionArtwork.Frame frame = WorldTransitionArtwork.Frame.fit(width, height - 26);
		if (frame == null) {
			super.renderBackground(graphics, mouseX, mouseY, delta);
			return;
		}
		WorldTransitionArtwork.backdrop(graphics, width, height);
		WorldTransitionArtwork.preparing(graphics, frame, Util.getMillis(), minecraft.options.panoramaSpeed().get());
		NeoForge.EVENT_BUS.post(new ScreenEvent.BackgroundRendered(this, graphics));
	}

	/** At ConnectScreen#init's bounds call, move the existing Cancel button, preserving its callback and hitbox. */
	@WrapOperation(method = "init", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/components/Button$Builder;bounds(IIII)"
			+ "Lnet/minecraft/client/gui/components/Button$Builder;"))
	private Button.Builder cfhcore$placeCancel(Button.Builder button, int x, int y,
			int w, int h, Operation<Button.Builder> original) {
		WorldTransitionArtwork.Frame frame = WorldTransitionArtwork.Frame.fit(width, height - 26);
		if (frame == null) {
			return original.call(button, x, y, w, h);
		}
		return original.call(button, frame.labelX(), frame.y() + frame.height() + 5, Math.min(w, frame.labelWidth()), h);
	}

	/** At ConnectScreen#render's status text draw, keep the live native handshake message and narration. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;"
			+ "Lnet/minecraft/network/chat/Component;III)V"))
	private void cfhcore$drawStatus(GuiGraphics graphics, Font font, Component status,
			int x, int y, int color, Operation<Void> original) {
		WorldTransitionArtwork.Frame frame = WorldTransitionArtwork.Frame.fit(width, height - 26);
		if (frame == null) {
			original.call(graphics, font, status, x, y, color);
			return;
		}
		graphics.enableScissor(frame.labelX(), frame.labelY(),
			frame.labelX() + frame.labelWidth(), frame.labelY() + frame.labelHeight());
		try {
			graphics.drawWordWrap(font, status, frame.labelX(), frame.labelY(), frame.labelWidth(), WorldTransitionArtwork.INK);
		} finally {
			graphics.disableScissor();
		}
	}
}
