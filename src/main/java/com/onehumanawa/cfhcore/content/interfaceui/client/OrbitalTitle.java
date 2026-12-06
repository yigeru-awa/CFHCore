package com.onehumanawa.cfhcore.content.interfaceui.client;

import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.CFHCore;

/** The two original CFH title marks, used by both main and escape compositions. */
public final class OrbitalTitle {
	private static final ResourceLocation TITLE = CFHCore.location("textures/gui/title/create.png");
	private static final ResourceLocation SUBTITLE = CFHCore.location("textures/gui/title/forge_of_horizons.png");

	private OrbitalTitle() {
	}

	public static void logo(GuiGraphics g, int x, int y, int width, float alpha, float tint) {
		int h = Math.max(1, Math.round(width * (207F / 814)));
		int sub = Math.max(1, Math.round(width * .56F));
		int subHeight = Math.max(1, Math.round(sub * (90F / 914)));
		boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
		float[] color = RenderSystem.getShaderColor();
		float r = color[0];
		float green = color[1];
		float b = color[2];
		float a = color[3];
		RenderSystem.enableBlend();
		try {
			g.setColor(tint * r, tint * green, tint * b, alpha * a);
			g.blit(TITLE, x, y, width, h, 0, 0, 814, 207, 814, 207);
			g.blit(SUBTITLE, x + (width - sub) / 2, y + h - Math.min(5, h - 1), sub, subHeight, 0, 0, 914, 90, 914, 90);
		} finally {
			g.setColor(r, green, b, a);
			if (!blend) {
				RenderSystem.disableBlend();
			}
		}
	}
}
