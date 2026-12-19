package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPLoadWindow;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.interfaceui.client.Projection;

@Mixin(AbstractSelectionList.class)
abstract class AbstractSelectionListMixin extends AbstractWidget {
	@Shadow protected abstract boolean isSelectedItem(int index);

	protected AbstractSelectionListMixin(int x, int y, int width, int height, Component title) {
		super(x, y, width, height, title);
	}

	/** At the two list material passes, keep the load window's single well; still draw native rows, scissor and scrollbar. */
	@Inject(method = {"renderListBackground", "renderListSeparators"}, at = @At("HEAD"), cancellable = true)
	private void cfhcore$keepWindowWell(GuiGraphics graphics, CallbackInfo ci) {
		if (cfhcore$isOwnedList()) {
			ci.cancel();
		}
	}

	/** At renderItem HEAD, tint just the hovered row, inside the native list scissor. */
	@Inject(method = "renderItem", at = @At("HEAD"))
	private void cfhcore$drawHover(GuiGraphics graphics, int mouseX, int mouseY, float delta, int index,
			int left, int top, int rowWidth, int rowHeight, CallbackInfo ci) {
		if (cfhcore$isOwnedList() && !isSelectedItem(index) && isMouseOver(mouseX, mouseY)
				&& mouseX >= left && mouseX < left + rowWidth - 2 && mouseY >= top && mouseY < top + rowHeight) {
			cfhcore$row(graphics, top, rowWidth, rowHeight, false);
		}
	}

	/** At renderSelection HEAD, replace only the owned selection; native selection, input and narration are unchanged. */
	@Inject(method = "renderSelection", at = @At("HEAD"), cancellable = true)
	private void cfhcore$drawSelection(GuiGraphics graphics, int top, int rowWidth, int rowHeight,
			int outline, int background, CallbackInfo ci) {
		if (cfhcore$isOwnedList()) {
			cfhcore$row(graphics, top, rowWidth, rowHeight, true);
			ci.cancel();
		}
	}

	@Unique
	private boolean cfhcore$isOwnedList() {
		return Minecraft.getInstance().screen instanceof DSPLoadWindow.Host host && host.cfhcore$browser().ownsList(this);
	}

	@Unique
	private void cfhcore$row(GuiGraphics g, int top, int w, int h, boolean selected) {
		int left = getX() + (width - w) / 2;
		var mesh = OrbitalGeometry.widget(g, 0);
		int ink = selected && isFocused() ? DSPStyle.BAR : DSPStyle.WASH;
		Projection.selection(mesh, left, top - 1, w, h + 2, DSPStyle.fade(ink, selected ? 1F : .42F));
		mesh.finish();
	}
}
