package com.onehumanawa.cfhcore.content.gui.client.mixin.transition;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.gui.client.menu.WorldTransitionArtwork;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(GenericMessageScreen.class)
abstract class WorldPreparationScreenMixin extends Screen {
	@Unique
	private boolean cfhcore$usesTransitionLabel;
	@Unique
	private long cfhcore$preparationStarted;

	protected WorldPreparationScreenMixin(Component title) {
		super(title);
	}

	/** At GenericMessageScreen#init, keep the stock message and narration but suppress interactive focus chrome. */
	@WrapOperation(method = "init", at = @At(value = "NEW", target =
		"(ILnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/Font;I)"
			+ "Lnet/minecraft/client/gui/components/FocusableTextWidget;"))
	private FocusableTextWidget cfhcore$preparationText(int width, Component message, Font font, int padding,
			Operation<FocusableTextWidget> original) {
		cfhcore$usesTransitionLabel = ((Screen) this).getClass() == GenericMessageScreen.class;
		if (!cfhcore$usesTransitionLabel) {
			return original.call(width, message, font, padding);
		}
		cfhcore$preparationStarted = Util.getMillis();
		FocusableTextWidget label = new FocusableTextWidget(width, message, font, false, padding);
		label.active = false;
		return label;
	}

	/** At GenericMessageScreen#repositionElements's setPosition call, keep the same widget and move it to the panel. */
	@WrapOperation(method = "repositionElements", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/components/FocusableTextWidget;setPosition(II)V"))
	private void cfhcore$positionPreparationText(FocusableTextWidget widget, int x, int y, Operation<Void> original) {
		if (!cfhcore$usesTransitionLabel) {
			original.call(widget, x, y);
			return;
		}
		WorldTransitionArtwork.Frame frame = WorldTransitionArtwork.Frame.fit(width, height);
		if (frame == null) {
			widget.setCentered(true);
			widget.setColor(0xFFFFFFFF);
			original.call(widget, x, y);
			return;
		}
		widget.setMaxWidth(frame.labelWidth());
		widget.setCentered(false);
		widget.setColor(WorldTransitionArtwork.INK);
		int yOffset = Math.max(0, (frame.labelHeight() - widget.getHeight()) / 2);
		original.call(widget, frame.labelX(), frame.labelY() + yOffset);
	}

	/** At GenericMessageScreen#renderBackground HEAD, replace only the world-preparation backdrop and chrome. */
	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void cfhcore$drawWorldPreparation(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (cfhcore$usesTransitionLabel) {
			WorldTransitionArtwork.backdrop(graphics, width, height);
			WorldTransitionArtwork.Frame frame = WorldTransitionArtwork.Frame.fit(width, height);
			if (frame != null) {
				long elapsed = Util.getMillis() - cfhcore$preparationStarted;
				WorldTransitionArtwork.preparing(graphics, frame, elapsed, minecraft.options.panoramaSpeed().get());
			}
			ci.cancel();
		}
	}
}
