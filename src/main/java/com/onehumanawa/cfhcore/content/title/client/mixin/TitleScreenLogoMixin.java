package com.onehumanawa.cfhcore.content.title.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.CFHCore;

@Mixin(TitleScreen.class)
abstract class TitleScreenLogoMixin {
	@Unique
	private static final ResourceLocation CFHCORE$TITLE = CFHCore.location("textures/gui/title/create.png");
	@Unique
	private static final ResourceLocation CFHCORE$SUBTITLE = CFHCore.location("textures/gui/title/forge_of_horizons.png");
	@Unique
	private static final int CFHCORE$TITLE_TEXTURE_WIDTH = 814;
	@Unique
	private static final int CFHCORE$TITLE_TEXTURE_HEIGHT = 207;
	@Unique
	private static final int CFHCORE$SUBTITLE_TEXTURE_WIDTH = 914;
	@Unique
	private static final int CFHCORE$SUBTITLE_TEXTURE_HEIGHT = 90;

	/** Replaces the LogoRenderer invocation in TitleScreen#render without altering the rest of the menu. */
	@WrapOperation(
		method = "render",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/LogoRenderer;renderLogo"
				+ "(Lnet/minecraft/client/gui/GuiGraphics;IF)V"
		)
	)
	private void cfhcore$renderTitle(LogoRenderer logo, GuiGraphics graphics, int screenWidth, float alpha,
			Operation<Void> original) {
		int centerX = screenWidth / 2;
		int top = LogoRenderer.DEFAULT_HEIGHT_OFFSET;
		int titleWidth = 205;
		int titleHeight = Math.round((float) titleWidth * CFHCORE$TITLE_TEXTURE_HEIGHT / CFHCORE$TITLE_TEXTURE_WIDTH);
		int subtitleWidth = 102;
		int subtitleHeight = Math.round((float) subtitleWidth * CFHCORE$SUBTITLE_TEXTURE_HEIGHT
			/ CFHCORE$SUBTITLE_TEXTURE_WIDTH);
		int overlap = 6;

		RenderSystem.enableBlend();
		graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
		graphics.blit(CFHCORE$TITLE, centerX - titleWidth / 2, top, titleWidth, titleHeight,
			0.0F, 0.0F, CFHCORE$TITLE_TEXTURE_WIDTH, CFHCORE$TITLE_TEXTURE_HEIGHT,
			CFHCORE$TITLE_TEXTURE_WIDTH, CFHCORE$TITLE_TEXTURE_HEIGHT);
		graphics.blit(CFHCORE$SUBTITLE, centerX - subtitleWidth / 2, top + titleHeight - overlap,
			subtitleWidth, subtitleHeight, 0.0F, 0.0F, CFHCORE$SUBTITLE_TEXTURE_WIDTH, CFHCORE$SUBTITLE_TEXTURE_HEIGHT,
			CFHCORE$SUBTITLE_TEXTURE_WIDTH, CFHCORE$SUBTITLE_TEXTURE_HEIGHT);
		graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.disableBlend();
	}
}
