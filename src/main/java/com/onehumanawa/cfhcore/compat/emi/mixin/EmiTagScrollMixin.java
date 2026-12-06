package com.onehumanawa.cfhcore.compat.emi.mixin;

import java.util.List;

import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.screen.WidgetGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.neoforged.fml.ModList;

import com.onehumanawa.cfhcore.compat.emi.TagRecipeWidget;

@Pseudo
@Mixin(targets = "dev.emi.emi.screen.RecipeScreen", remap = false)
abstract class EmiTagScrollMixin {
	@Shadow private List<WidgetGroup> currentPage;

	/** Before EMI changes pages in mouseScrolled, let the native tag grid consume its own wheel events. */
	@Inject(method = "mouseScrolled(DDDD)Z", at = @At("HEAD"), cancellable = true, require = 0)
	private void cfhcore$scrollTagGrid(double x, double y, double horizontal, double vertical, CallbackInfoReturnable<Boolean> cir) {
		if (!ModList.get().isLoaded("jei")) {
			return;
		}
		for (WidgetGroup group : currentPage) {
			for (Widget widget : group.widgets) {
				if (widget instanceof TagRecipeWidget tag && tag.scroll(x - group.x(), y - group.y(), horizontal, vertical)) {
					cir.setReturnValue(true);
					return;
				}
			}
		}
	}
}
