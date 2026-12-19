package com.onehumanawa.cfhcore.content.interfaceui.client.inventory;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.interfaceui.client.Projection;

/** Layer order and tints from the Player Inventory and Storage Window panels, adapted to native slot pitch. */
public final class StorageGlass {
	public static final int SHORTCUT_WIDTH = 51;

	public static final int TITLE_OFFSET = 2 * SHORTCUT_WIDTH + 10;

	/** Creative paging occupies the band from top - 50 to top - 30. */
	public static int creativeShortcutY(int top) {
		return Math.max(0, top - 68);
	}

	public static int creativeShortcutX(int left, int top, int width, boolean team) {
		if (top >= 66) {
			return shortcutX(left, team);
		}
		// Short windows lack a full row above the arrows. Leave the centered page number clear.
		return left + (team ? 24 : width - 24 - SHORTCUT_WIDTH);
	}

	public static int shortcutX(int left, boolean team) {
		return left + 4 + (team ? 0 : SHORTCUT_WIDTH + 2);
	}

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
		Projection.panel(g, x, y, w, h);
	}

	static void marks(OrbitalGeometry g, int right, int y) {
		g.beam(right - 30, y, 24, .8F, DSPStyle.SIGNAL_SOFT);
		g.glow(right - 12, y, 6, 3, 0x6972F7FF);
		g.plate(right - 13, y - 1, 2, 2, 1, DSPStyle.TEXT, DSPStyle.SIGNAL);
	}

	static void grid(OrbitalGeometry g, int x, int y, int w, int h) {
		Projection.field(g, x, y, w, h, false);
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
				Projection.cell(g, x + slot.x, y + slot.y, 16, 16);
			}
		}
	}

	private static boolean inside(Slot slot, int w, int h) {
		return slot.x >= 0 && slot.y >= 0 && slot.x + 16 <= w && slot.y + 16 <= h && slot.isActive();
	}
}
