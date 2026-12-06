package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import java.util.function.Consumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPOptionWindow;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPRoot;

@Mixin(OptionsScreen.class)
abstract class OptionsScreenMixin extends Screen implements DSPRoot {
	@Unique private final DSPOptionWindow cfhcore$options = new DSPOptionWindow();

	protected OptionsScreenMixin(Component title) {
		super(title);
	}

	/** Capture only widgets from the vanilla layout visitor in OptionsScreen#init, not mod additions. */
	@ModifyArg(method = "init", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/layouts/HeaderAndFooterLayout;visitWidgets(Ljava/util/function/Consumer;)V"), index = 0)
	private Consumer<AbstractWidget> cfhcore$capture(Consumer<AbstractWidget> register) {
		return cfhcore$options.capture(register);
	}

	/** At repositionElements HEAD, detach our old tab controls before vanilla measures its own widgets. */
	@Inject(method = "repositionElements", at = @At("HEAD"))
	private void cfhcore$reset(CallbackInfo ci) {
		cfhcore$options.reset(this, this::removeWidget);
	}

	/** At repositionElements TAIL, mount the actual option pages on first open, return and resize. */
	@Inject(method = "repositionElements", at = @At("TAIL"))
	private void cfhcore$mount(CallbackInfo ci) {
		cfhcore$options.mount(this, minecraft, this::addRenderableWidget);
	}

	@Override
	public DSPButton.Skin cfhcore$skin(AbstractWidget widget) {
		return cfhcore$options.skin(widget);
	}

	@Override
	protected void renderMenuBackground(GuiGraphics graphics) {
		cfhcore$options.paint(graphics, font, this, minecraft);
	}
}
