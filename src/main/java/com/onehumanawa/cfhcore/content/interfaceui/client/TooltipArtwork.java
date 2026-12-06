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
		g.gradient(x, y, width, height, 0xF0364A57, 0xF51C2832);
		g.rect(x, y, width, .65F, DSPStyle.LINE);
		g.rect(x, y + 1, .95F, height - 2, DSPStyle.CONTROL_OVER);
		g.rect(x, y + 1, .95F, Math.min(4F, height - 2), DSPStyle.BAR);
		g.finish();
	}
}
