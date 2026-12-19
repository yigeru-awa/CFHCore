package com.onehumanawa.cfhcore.compat.emi.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.content.gui.client.artwork.PackArtwork;

@Pseudo
@Mixin(targets = "dev.emi.emi.EmiRenderHelper", remap = false)
abstract class EmiChromeMixin {
	/** At drawNinePatch HEAD, replace known panel crops before tiling, and retain the native recipe overlays. */
	@Inject(method = "drawNinePatch", at = @At("HEAD"), cancellable = true, require = 0)
	private static void cfhcore$drawChrome(@Coerce Object context, ResourceLocation texture, int x, int y, int w, int h,
			int u, int v, int border, int center, CallbackInfo ci) {
		if (context instanceof EmiGuiContextAccessor accessor
				&& PackArtwork.emiPatch(accessor.cfhcore$raw(), texture, x, y, w, h, u, v, border, center)) {
			ci.cancel();
		}
	}
}
