package com.onehumanawa.cfhcore.content.interfaceui.client.inventory;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;

/** Layer order and tints from the Player Inventory and Storage Window panels, adapted to native slot pitch. */
public final class StorageGlass {
	private static final int SHADOW = 0x50000000;
	private static final int TINT = 0xCE002C37;
	private static final int RIM = 0x4BA7E9FF;
	private static final int GLASS = 0x2561D8FF;
	private static final int MARK = 0x2261D8FF;
	private static final int BEVEL = 0x890E1A24;
	private static final int CELL = 0x10A7E9FF;
	private static final int HEADER = 16;
	private static final int PITCH = 18;
	public static final int CURSOR = 0x56A7E9FF;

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
		g.rect(x, y, w, h, TINT);
		g.gradient(x + 1, y + 1, w - 2, h - 2, GLASS, 0x0261D8FF);
		g.frame(x, y, w, h, RIM);
	}

	static void marks(OrbitalGeometry g, int right, int y) {
		for (int i = 0; i < 4; i++) {
			g.rect(right - (4 - i) * 6, y, 4, 1.4F, MARK);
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
