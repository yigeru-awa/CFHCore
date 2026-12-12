package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.gui.GuiGraphics;

/** A compact glass caption at the native tooltip origin and depth; no changes to measuring or text layout. */
public final class TooltipArtwork {
	private TooltipArtwork() {
	}

	public static void caption(GuiGraphics graphics, float textX, float textY, int w, int h, int z, int padding) {
		float x = textX - padding;
		float y = textY - padding;
		float width = w + 2 * padding;
		float height = h + 2 * padding;
		OrbitalGeometry g = OrbitalGeometry.widget(graphics, z);
		g.rect(x + 1, y + height, width, 1, 0x40000000);
		g.instrument(x, y, width, height, 2.5F, .7F, DSPStyle.LINE, 0xFA132C41, 0xFA070F1E);
		g.rect(x + 3, y, Math.min(12F, width - 6), 1F, DSPStyle.BAR);
		g.finish();
	}
}
