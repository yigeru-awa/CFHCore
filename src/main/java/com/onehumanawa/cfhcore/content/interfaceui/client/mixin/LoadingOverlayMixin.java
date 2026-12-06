package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import java.util.function.IntSupplier;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalScene;
import com.onehumanawa.cfhcore.content.interfaceui.client.WorldTransitionArtwork;

@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
	@Shadow private float currentProgress;

	/** At the native fade rectangles, substitute the shader with exactly the native backdrop alpha. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target =
		"Lnet/minecraft/client/gui/GuiGraphics;fill(Lnet/minecraft/client/renderer/RenderType;IIIII)V"))
	private void cfhcore$reloadFade(GuiGraphics graphics, RenderType layer, int x, int y, int right, int bottom,
			int argb, Operation<Void> original) {
		if (((Object) this).getClass() != LoadingOverlay.class
				|| !OrbitalScene.transition(graphics, right - x, bottom - y, (argb >>> 24) / 255F)) {
			original.call(graphics, layer, x, y, right, bottom, argb);
		}
	}

	/** After the native opaque clear, paint the shader before the indicators. No shader exists at the earliest startup. */
	@Inject(method = "render", at = @At(value = "INVOKE", target =
		"Lcom/mojang/blaze3d/platform/GlStateManager;_clear(IZ)V", shift = At.Shift.AFTER))
	private void cfhcore$reloadOpaque(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (((Object) this).getClass() == LoadingOverlay.class) {
			OrbitalScene.transition(graphics, graphics.guiWidth(), graphics.guiHeight(), 1F);
		}
	}
	@Shadow private long fadeInStart;
	@Shadow private long fadeOutStart;

	/** At render's three background-color reads, keep vanilla clear/fade ordering with a graphite base. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"))
	private int cfhcore$reloadBackground(IntSupplier colors, Operation<Integer> original) {
		return ((Object) this).getClass() == LoadingOverlay.class ? 0xFF0E1721 : original.call(colors);
	}

	/** At render's Mojang texture blits, reserve the mark for the regular GUI render state after drawing the veil. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit"
		+ "(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V"))
	private void cfhcore$skipTexture(GuiGraphics graphics, ResourceLocation id, int x, int y, int w, int h,
			float u, float v, int sourceW, int sourceH, int textureW, int textureH, Operation<Void> original) {
		if (((Object) this).getClass() != LoadingOverlay.class || !id.getNamespace().equals("minecraft")
				|| !id.getPath().equals("textures/gui/title/mojangstudios.png")) {
			original.call(graphics, id, x, y, w, h, u, v, sourceW, sourceH, textureW, textureH);
		}
	}

	/** At drawProgressBar HEAD, display the same smoothed reload fraction in the original progress area. */
	@Inject(method = "drawProgressBar", at = @At("HEAD"), cancellable = true)
	private void cfhcore$reloadProgress(GuiGraphics graphics, int left, int top, int right, int bottom, float opacity, CallbackInfo ci) {
		if (((Object) this).getClass() == LoadingOverlay.class) {
			OrbitalGeometry g = OrbitalGeometry.widget(graphics, 0);
			int w = Math.min(210, right - left);
			WorldTransitionArtwork.bar(g, (left + right - w) / 2, (top + bottom) / 2 - 2, w, currentProgress, opacity);
			g.finish();
			ci.cancel();
		}
	}

	/** At render TAIL, after native blend/depth restoration, draw a texture- and font-free orbital indicator. */
	@Inject(method = "render", at = @At("TAIL"))
	private void cfhcore$reloadMark(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (((Object) this).getClass() == LoadingOverlay.class) {
			long now = Util.getMillis();
			float opacity = fadeInStart < 0 ? 1 : Mth.clamp((now - fadeInStart) / 500F, 0, 1);
			if (fadeOutStart >= 0) {
				opacity *= 1 - Mth.clamp((now - fadeOutStart - 1000L) / 1000F, 0, 1);
			}
			WorldTransitionArtwork.reloadMark(graphics, opacity);
		}
	}
}
