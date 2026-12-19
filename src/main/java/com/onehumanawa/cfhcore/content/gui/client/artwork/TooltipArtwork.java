package com.onehumanawa.cfhcore.content.gui.client.artwork;

import net.minecraft.client.gui.GuiGraphics;

import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry;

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
		g.rounded(x, y, width, height, 4F, .65F, DSPStyle.LINE_SOFT, 0xF0112E47, 0xF3080E24);
		g.beam(x, y + .6F, width, 1, DSPStyle.SIGNAL);
		g.beam(x, y + height - .5F, width, .7F, DSPStyle.LILAC);
		g.finish();
	}
}
