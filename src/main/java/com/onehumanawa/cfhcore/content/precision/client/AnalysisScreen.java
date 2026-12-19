package com.onehumanawa.cfhcore.content.precision.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A read-only HorizonOS report with no client-side progress controls. */
public final class AnalysisScreen extends Screen {
	private final Component report;

	private AnalysisScreen(Component report) {
		super(Component.translatable("cfhcore.precision.title"));
		this.report = report;
	}

	public static void open(Component report) {
		Minecraft.getInstance().setScreen(new AnalysisScreen(report));
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		int w = Math.min(364, width - 16);
		int x = (width - w) / 2;
		var lines = font.split(report, w - 24);
		int h = 68 + lines.size() * 12;
		int y = (height - h) / 2;
		graphics.fill(x, y, x + w, y + h, 0xFA0C1B26);
		graphics.renderOutline(x, y, w, h, 0xFF487882);
		graphics.fill(x, y, x + 3, y + 27, 0xFF79E6F0);
		graphics.drawString(font, title, x + 12, y + 10, 0xFF79E6F0);
		graphics.fill(x + 12, y + 27, x + w - 12, y + 28, 0xFF335261);
		int row = y + 37;
		for (var line : lines) {
			graphics.drawString(font, line, x + 12, row, 0xFFDBEDF2);
			row += 12;
		}
		graphics.drawString(font, Component.translatable("cfhcore.precision.access"), x + 12, row + 9, 0xFFFFCB82);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
