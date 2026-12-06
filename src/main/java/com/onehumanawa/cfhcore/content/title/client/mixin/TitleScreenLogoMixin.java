package com.onehumanawa.cfhcore.content.title.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.realmsclient.gui.screens.RealmsNotificationsScreen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPMainMenu;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPRoot;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalScene;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalTitle;

@Mixin(TitleScreen.class)
abstract class TitleScreenLogoMixin extends Screen implements DSPRoot {
	@Shadow private float panoramaFade;
	@Unique private final DSPMainMenu cfhcore$menu = new DSPMainMenu();

	protected TitleScreenLogoMixin(Component title) {
		super(title);
	}

	/** After TitleScreen#init creates its controls, bind the main menu to the same callbacks and focus targets. */
	@Inject(method = "init", at = @At("TAIL"))
	private void cfhcore$mountMenu(CallbackInfo ci) {
		cfhcore$menu.mount(this, minecraft, this::addRenderableWidget);
	}

	@Override
	public DSPButton.Skin cfhcore$skin(AbstractWidget widget) {
		return cfhcore$menu.skin(widget);
	}

	/** Before TitleScreen#mouseClicked invokes either native route, capture a press on a mounted title action only. */
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void cfhcore$press(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
		if (cfhcore$menu.press(this, minecraft, x, y, button)) {
			cir.setReturnValue(true);
		}
	}

	/** Route a captured release to the same native button; other controls use the normal event path. */
	@Override
	public boolean mouseReleased(double x, double y, int button) {
		return cfhcore$menu.release(this, x, y, button) || super.mouseReleased(x, y, button);
	}

	/** At TitleScreen#removed HEAD discard any unfinished gesture before native notification cleanup. */
	@Inject(method = "removed", at = @At("HEAD"))
	private void cfhcore$cancelPress(CallbackInfo ci) {
		cfhcore$menu.cancelPress();
	}

	/** Substitute only the panorama pass in TitleScreen#render; let the native widget fade and NeoForge hooks run. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/screens/TitleScreen;renderPanorama(Lnet/minecraft/client/gui/GuiGraphics;F)V"))
	private void cfhcore$drawScene(TitleScreen screen, GuiGraphics g, float delta, Operation<Void> original) {
		OrbitalScene.render(g, width, height, panoramaFade, width < height);
	}

	/** At the logo invocation, anchor both original CFH title textures to the reference masthead. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/LogoRenderer;"
		+ "renderLogo(Lnet/minecraft/client/gui/GuiGraphics;IF)V"))
	private void cfhcore$logo(LogoRenderer logo, GuiGraphics g, int screenWidth, float alpha, Operation<Void> original) {
		DSPMainMenu.Layout layout = cfhcore$menu.layout();
		if (layout != null) {
			OrbitalTitle.logo(g, layout.logoX(), layout.logoY(), layout.logoWidth(), alpha, 1F);
		} else {
			int w = Math.max(1, Math.min(145, Math.min(screenWidth - 12, height)));
			OrbitalTitle.logo(g, (screenWidth - w) / 2, LogoRenderer.DEFAULT_HEIGHT_OFFSET, w, alpha, 1F);
		}
	}

	/** Move the optional splash into the caption area, outside the action column and branding footer. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/components/SplashRenderer;render(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/client/gui/Font;I)V"))
	private void cfhcore$splash(SplashRenderer splash, GuiGraphics g, int w, Font font, int alpha, Operation<Void> original) {
		DSPMainMenu.Layout layout = cfhcore$menu.layout();
		if (layout == null) {
			original.call(splash, g, w, font, alpha);
			return;
		}
		int left = Math.max(layout.left() + layout.width() + 10, w * 3 / 5);
		DSPButton.label(g, font, Component.literal(((SplashRendererAccessor) splash).cfhcore$getSplash()), left,
			layout.toolsY() + 32, w - left - 8, .9F, alpha | 0xBACFD4, true);
	}

	/** Keep Realms' draw-only status glyphs attached to its relocated title entry. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lcom/mojang/realmsclient/gui/screens/RealmsNotificationsScreen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
	private void cfhcore$notices(RealmsNotificationsScreen notices, GuiGraphics g, int mx, int my, float dt, Operation<Void> original) {
		DSPMainMenu.Layout layout = cfhcore$menu.layout();
		if (layout == null || minecraft.isDemo()) {
			original.call(notices, g, mx, my, dt);
			return;
		}
		int dx = Math.min(width - 2, layout.left() + layout.width() + 65) - (width / 2 + 100);
		int dy = layout.row(4).y() + (layout.rowHeight() - 12) / 2 - (height / 4 + 82);
		g.pose().pushPose();
		try {
			g.pose().translate(dx, dy, 0);
			original.call(notices, g, mx - dx, my - dy, dt);
		} finally {
			g.pose().popPose();
		}
	}
}
