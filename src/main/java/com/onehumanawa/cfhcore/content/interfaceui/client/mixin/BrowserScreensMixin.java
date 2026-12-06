package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPLoadWindow;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPRoot;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPStyle;

@Mixin({JoinMultiplayerScreen.class, SelectWorldScreen.class})
abstract class BrowserScreensMixin extends Screen implements DSPRoot, DSPLoadWindow.Host {
	@Unique private final DSPLoadWindow cfhcore$load = new DSPLoadWindow();

	protected BrowserScreensMixin(Component title) {
		super(title);
	}

	/** At init TAIL, arrange the already registered list, search box and native actions in the load window. */
	@Inject(method = "init", at = @At("TAIL"))
	private void cfhcore$mountBrowser(CallbackInfo ci) {
		cfhcore$load.mount(this, minecraft);
	}

	@Override
	public DSPLoadWindow cfhcore$browser() {
		return cfhcore$load;
	}

	@Override
	public DSPButton.Skin cfhcore$skin(AbstractWidget widget) {
		return cfhcore$load.skin(widget);
	}

	@Override
	protected void renderMenuBackground(GuiGraphics graphics) {
		cfhcore$load.paint(graphics, font, this);
	}

	/** In each browser's render, move only the native heading; do not interfere with search or list rendering. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
	private void cfhcore$heading(GuiGraphics g, Font font, Component text, int x, int y, int color, Operation<Void> original) {
		DSPLoadWindow.Layout frame = cfhcore$load.layout();
		if (frame == null) {
			original.call(g, font, text, x, y, color);
		} else {
			DSPButton.label(g, font, text, frame.margin(), frame.listBox().y() / 2F, width / 2 - frame.margin(),
				Math.max(1.15F, frame.listBox().y() / 30F), DSPStyle.TEXT, false);
		}
	}
}
