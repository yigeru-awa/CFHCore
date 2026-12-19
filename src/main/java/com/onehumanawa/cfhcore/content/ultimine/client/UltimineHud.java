package com.onehumanawa.cfhcore.content.ultimine.client;

import java.util.Locale;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.ultimine.MiningShape;

/** Keep translated components, not resolved text or widths, so resource and language switches remain live. */
final class UltimineHud {
	private static final String PREFIX = "cfhcore.ultimine.";
	private static final Component[] LABELS = MiningShape.MODES.stream()
		.map(shape -> Component.translatable(PREFIX + shape.name().toLowerCase(Locale.ROOT)))
		.toArray(Component[]::new);
	private static final Component SHIFT = Component.translatable(PREFIX + "hint", "Shift");
	private static final Component CONTROL = Component.translatable(PREFIX + "hint", "Ctrl");
	private static int lastCount = -1;
	private static Component status;

	private UltimineHud() {}

	static void draw(GuiGraphics graphics, Font font, int mode, int count, boolean menu, boolean shiftBound) {
		if (count != lastCount) {
			status = Component.translatable(PREFIX + (count > 0 ? "active" : "inactive"), count);
			lastCount = count;
		}
		var hint = shiftBound ? CONTROL : SHIFT;
		int range = menu ? 2 : 0;
		int indent = menu ? 12 : 0;
		int width = Math.max(font.width(status), menu ? 0 : font.width(hint));
		for (int i = -range; i <= range; i++) {
			width = Math.max(width, indent + font.width(label(mode + i)));
		}

		// Reserve the first HUD row for the performance overlay.
		int step = font.lineHeight + 2;
		int left = 3;
		int top = step + 4;
		int rows = menu ? 2 * range + 2 : 3;
		int height = rows * step + 6;
		graphics.fill(left, top, left + width + 12, top + height, 0xC0181818);
		graphics.renderOutline(left, top, width + 12, height, 0xCC999999);
		int x = left + 6;
		int y = top + 4;
		graphics.drawString(font, status, x, y, count > 0 ? 0xFF80FF80 : 0xFFFF8080);
		for (int i = -range; i <= range; i++) {
			y += step;
			graphics.drawString(font, label(mode + i), x + indent, y, i == 0 ? 0xFFFFFF55 : 0xFFAAAAAA);
			if (menu && i == 0) {
				graphics.drawString(font, ">", x, y, 0xFFFFFF55);
			}
		}
		if (!menu) {
			graphics.drawString(font, hint, x, y + step, 0xFFAAAAAA);
		}
	}

	private static Component label(int index) {
		return LABELS[Math.floorMod(index, LABELS.length)];
	}
}
