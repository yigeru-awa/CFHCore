package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPEscapeMenu;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPRoot;

@Mixin(PauseScreen.class)
abstract class PauseScreenMixin extends Screen implements DSPRoot {
	@Shadow public abstract boolean showsPauseMenu();
	@Unique private final DSPEscapeMenu cfhcore$escape = new DSPEscapeMenu();

	protected PauseScreenMixin(Component title) {
		super(title);
	}

	/** At PauseScreen#init TAIL, bind the pause pages after vanilla has chosen its local or multiplayer actions. */
	@Inject(method = "init", at = @At("TAIL"))
	private void cfhcore$mountEscape(CallbackInfo ci) {
		if (showsPauseMenu()) {
			cfhcore$escape.mount(this, minecraft.getWindow().getHeight(), this::addRenderableWidget);
		}
	}

	@Override
	public DSPButton.Skin cfhcore$skin(AbstractWidget widget) {
		return cfhcore$escape.skin(widget);
	}

	/** Replace the native menu texture only; the world blur and NeoForge background event retain their order. */
	@Override
	protected void renderMenuBackground(GuiGraphics graphics) {
		if (cfhcore$escape.mounted()) {
			cfhcore$escape.render(graphics, font, height);
		} else {
			super.renderMenuBackground(graphics);
		}
	}

	/** Native pointer dispatch assigns focus after the callback; a page switch can hide that button. */
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		boolean handled = super.mouseClicked(mouseX, mouseY, button);
		if (handled && minecraft.screen == this) {
			cfhcore$escape.restoreVisibleFocus(this);
		}
		return handled;
	}

	/** Escape returns from the secondary action list before closing the native pause screen. */
	@Override
	public void onClose() {
		if (!cfhcore$escape.back(this)) {
			super.onClose();
		}
	}

	/** At the draft badge draw in PauseScreen#render, suppress it only on pages without the disconnect button. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
	private void cfhcore$draft(GuiGraphics g, ResourceLocation sprite, int x, int y, int w, int h, Operation<Void> original) {
		if (!cfhcore$escape.hiddenLeave()) {
			original.call(g, sprite, x, y, w, h);
		}
	}
}
