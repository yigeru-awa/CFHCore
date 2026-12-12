package com.onehumanawa.cfhcore.content.interfaceui.client.inventory;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;

/** Layer order and tints from the Player Inventory and Storage Window panels, adapted to native slot pitch. */
public final class StorageGlass {
	private static final int SHADOW = 0x50000000;
	private static final int RIM = DSPStyle.LINE_SOFT;
	private static final int BEVEL = 0xB0060E1B;
	private static final int CELL = 0x1675CBFF;
	private static final int HEADER = 16;
	private static final int PITCH = 18;
	public static final int CURSOR = 0x5E8DEBFF;

	private StorageGlass() {
	}

	static int headerHeight(int top) {
		return top >= HEADER + 2 ? HEADER : 0;
	}

	/** The drawn title strip is part of the window, not a place to drop a carried stack. */
	public static boolean inHeader(int left, int top, int width, double mouseX, double mouseY) {
		return mouseX >= left && mouseX < left + width && mouseY >= top - headerHeight(top) && mouseY < top;
	}

	static void window(OrbitalGeometry g, int x, int y, int w, int h) {
		g.rect(x + 1, y + 2, w, h, SHADOW);
		g.instrument(x, y, w, h, 4F, .8F, DSPStyle.LINE, 0xEA18354C, 0xED091421);
		g.rect(x + 6, y, Math.min(22, w / 3F), 1, DSPStyle.SIGNAL);
	}

	static void marks(OrbitalGeometry g, int right, int y) {
		for (int i = 0; i < 4; i++) {
			float x = right - (4 - i) * 5;
			g.line(x, y + 2, x + 2, y - 2, 1.6F, i == 3 ? DSPStyle.BAR : DSPStyle.SIGNAL_SOFT);
		}
	}

	static void grid(OrbitalGeometry g, int x, int y, int w, int h) {
		g.rect(x, y, w, h, BEVEL);
		g.rect(x, y, w, .7F, 0x64050E14);
		g.rect(x, y + h - .7F, w, .7F, RIM);
	}

	public static void search(GuiGraphics graphics, int x, int y, int w, int h) {
		OrbitalGeometry g = new OrbitalGeometry(graphics, 0);
		grid(g, x - 2, y - 1, w + 4, h + 2);
		g.finish();
	}

	/** Merge native runs of slots into storage bays. No inferred slots, rearranged hitboxes or per-frame collections. */
	static void bays(OrbitalGeometry g, List<Slot> slots, int x, int y, int width, int height) {
		int bx = 0, by = 0, cols = 0, rows = 0;
		for (int i = 0; i < slots.size();) {
			Slot first = slots.get(i++);
			if (!inside(first, width, height)) {
				continue;
			}
			int count = 1;
			while (i < slots.size()) {
				Slot next = slots.get(i);
				if (next.y != first.y || next.x != first.x + count * PITCH || !inside(next, width, height)) {
					break;
				}
				i++;
				count++;
			}
			if (cols == count && bx == first.x && first.y == by + rows * PITCH) {
				rows++;
			} else {
				if (rows > 0) {
					grid(g, x + bx - 1, y + by - 1, cols * PITCH, rows * PITCH);
				}
				bx = first.x;
				by = first.y;
				cols = count;
				rows = 1;
			}
		}
		if (rows > 0) {
			grid(g, x + bx - 1, y + by - 1, cols * PITCH, rows * PITCH);
		}
		for (int i = 0; i < slots.size(); i++) {
			Slot slot = slots.get(i);
			if (inside(slot, width, height)) {
				g.rect(x + slot.x, y + slot.y, 16, 16, CELL);
			}
		}
	}

	private static boolean inside(Slot slot, int w, int h) {
		return slot.x >= 0 && slot.y >= 0 && slot.x + 16 <= w && slot.y + 16 <= h && slot.isActive();
	}
}
