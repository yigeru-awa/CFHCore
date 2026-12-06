package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import net.neoforged.neoforge.client.gui.widget.ModsButton;

import com.onehumanawa.cfhcore.content.interfaceui.client.CommandControls;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPMainMenuButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPRoot;

@Mixin(AbstractButton.class)
abstract class AbstractButtonMixin extends AbstractWidget {
	@Unique private DSPMainMenuButton cfhcore$motion;

	protected AbstractButtonMixin(int x, int y, int width, int height, Component text) {
		super(x, y, width, height, text);
	}

	/** At AbstractButton#renderWidget HEAD, only an owned menu skin may replace the complete widget face. */
	@Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
	private void cfhcore$renderCommand(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		Class<?> type = getClass();
		boolean icon = type == SpriteIconButton.CenteredIcon.class;
		if (type == Button.class || type == ModsButton.class || type == CycleButton.class || icon) {
			DSPButton.Skin skin = DSPRoot.skin(Minecraft.getInstance().screen, this);
			if (skin != null) {
				if (cfhcore$motion == null) {
					cfhcore$motion = new DSPMainMenuButton();
				}
				DSPButton.draw(graphics, this, skin, cfhcore$motion, alpha, icon);
				ci.cancel();
			}
		}
	}

	/** Replace the stock backing blit in AbstractButton#renderWidget, not its virtual renderString or input methods. */
	@WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
	private void cfhcore$nativeButtonFace(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int w, int h,
			Operation<Void> original) {
		if (CommandControls.stockFace(sprite)) {
			CommandControls.nativeFace(graphics, this, x, y, w, h);
		} else {
			original.call(graphics, sprite, x, y, w, h);
		}
	}
}
