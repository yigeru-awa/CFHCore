package com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer;

import java.util.function.Supplier;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A registered viewer category. The preview is optional and not part of discovery. */
public record ViewerCategory(ResourceLocation id, Component title, String source, String definition,
		Icon icon, Supplier<CategoryPreviewScreen.Layout> preview) {
	@FunctionalInterface
	public interface Icon {
		void draw(GuiGraphics graphics, int x, int y, float delta);
	}
}
