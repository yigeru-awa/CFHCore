package com.onehumanawa.cfhcore.content.gui.client.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.gui.client.DSPButton;
import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.gui.client.Projection;

/** The title mark and the eclipse move apart on the same timeline, leaving the action column in focus. */
public final class OrbitalIntro {
	public static final int DURATION_MS = 2500;
	private static final Component OPERATIONS = Component.translatable("cfhcore.interface.operations");

	private OrbitalIntro() {
	}

	public static void draw(GuiGraphics g, DSPMainMenu.Layout layout, float phase, float fade, int width, int height) {
		if (layout == null || phase <= .06F) {
			return;
		}
		float travel = smooth(.32F, .72F, phase);
		float size = Math.min(width * .62F, height * .78F);
		float startX = (width - size) * .5F;
		float startY = height * .46F - size * .155F;
		float x = startX + (layout.logoX() - startX) * travel;
		// Clear the first button before native labels start fading in at the halfway point.
		float y = startY + (layout.logoY() - startY) * smooth(.26F, .53F, phase);
		float scale = 1F + (size / layout.logoWidth() - 1F) * (1F - travel);
		g.pose().pushPose();
		try {
			g.pose().translate(x, y, 0);
			g.pose().scale(scale, scale, 1F);
			OrbitalTitle.logo(g, 0, 0, layout.logoWidth(), smooth(.06F, .25F, phase), 1F);
		} finally {
			g.pose().popPose();
		}
		float reveal = smooth(.68F, .95F, phase) * fade;
		if (reveal > 0) {
			int rows = Minecraft.getInstance().isDemo() ? 4 : 7;
			float base = Math.min(height - 12, layout.top() + layout.pitch() * rows + layout.rowHeight() * .34F);
			OrbitalGeometry light = OrbitalGeometry.widget(g, 0);
			Projection.emitter(light, layout.left() + layout.width() * .5F, base, layout.width(), base - layout.top(), reveal);
			light.finish();
			header(g, layout, reveal);
		}
	}

	private static void header(GuiGraphics g, DSPMainMenu.Layout layout, float reveal) {
		int gap = layout.top() - layout.logoY() - Math.round(layout.logoWidth() * .31F);
		if (gap < 14) {
			return;
		}
		int x = layout.left();
		float cy = layout.top() - Math.min(gap * .5F, layout.rowHeight() * .63F);
		float unit = Math.max(.9F, layout.rowHeight() / 30F);
		int labelWidth = Math.round(layout.width() * .7F);
		var font = Minecraft.getInstance().font;
		int lineStart = x + Math.min(labelWidth, Math.round(font.width(OPERATIONS) * unit)) + 6;
		float span = (x + layout.width() - lineStart) * reveal;
		OrbitalGeometry art = OrbitalGeometry.widget(g, 0);
		art.beam(lineStart, cy, span, .75F, DSPStyle.fade(DSPStyle.SIGNAL_SOFT, reveal));
		art.finish();
		DSPButton.label(g, font, OPERATIONS, x, cy, labelWidth, unit, DSPStyle.fade(DSPStyle.SIGNAL, reveal), false);
	}

	private static float smooth(float start, float end, float value) {
		float t = Math.clamp((value - start) / (end - start), 0F, 1F);
		return t * t * (3F - 2F * t);
	}
}
