package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.RecipeChrome;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.RecipeDraft.Field;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.RecipeDraft.Role;

/** Draw and hit-test the exact same cells. Page the longer list without hiding the opposite side. */
final class RecipeCanvas {
	private final List<Cell> cells = new ArrayList<>();
	private final List<Cell> items = new ArrayList<>();
	private final List<Cell> fluids = new ArrayList<>();
	private final List<Integer> inputs = new ArrayList<>();
	private final List<Integer> outputs = new ArrayList<>();
	private final int x, y, width, height, mid, centerY, inputPage, outputPage, page, pages;
	private final List<Field> fields;
	private final int selected, side;

	RecipeCanvas(int x, int y, int width, int height, int side, List<Field> fields, int selected) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		this.fields = fields;
		this.selected = selected;
		this.side = side;
		for (int i = 0; i < fields.size(); i++) {
			(fields.get(i).role() == Role.INPUT ? inputs : outputs).add(i);
		}
		centerY = y + (height - 3) / 2;
		int available = height - 49;
		int rows = Math.clamp(available / 20, 3, 5);
		int outCols = outputs.size() > rows && width >= 145 ? 2 : 1;
		int inCols = side > 0 ? side : Math.clamp((width - 34) / 20 - outCols, 2, 5);
		inputPage = side > 0 ? side * side : rows * inCols;
		outputPage = rows * outCols;
		pages = Math.max(1, Math.max(Math.ceilDiv(inputs.size(), inputPage), Math.ceilDiv(outputs.size(), outputPage)));
		page = Math.max(0, Math.max(inputs.indexOf(selected) / inputPage, outputs.indexOf(selected) / outputPage));
		int outWidth = Math.max(37, (width - 20) * (side >= 5 ? 23 : outCols == 2 ? 42 : 35) / 100);
		mid = x + width - outWidth - 10;
		layout(inputs, inputPage, inCols, side > 0 ? side : rows, x + 5, mid - x - 15, available);
		layout(outputs, outputPage, outCols, rows, mid + 10, outWidth - 5, available);
	}

	private void layout(List<Integer> indices, int capacity, int cols, int rows, int left, int w, int h) {
		if (indices.isEmpty()) {
			return;
		}
		int first = Math.min(page, (indices.size() - 1) / capacity) * capacity;
		int count = Math.min(capacity, indices.size() - first);
		int usableRows = Math.min(rows, Math.ceilDiv(count, cols));
		int step = Math.max(5, Math.min(width > 185 ? 32 : 26, Math.min(w / Math.min(count, cols), h / usableRows)));
		int top = centerY - Math.ceilDiv(count, cols) * step / 2;
		int start = left + (w - Math.min(count, cols) * step) / 2;
		for (int i = 0; i < count; i++) {
			int index = indices.get(first + i);
			Field field = fields.get(index);
			Rect2i area = new Rect2i(start + i % cols * step, top + i / cols * step, step - 1, step - 1);
			var cell = new Cell(index, area, WorkbenchCatalog.icon(field.item(), field.fluid()));
			cells.add(cell);
			if (!field.readOnly()) {
				(field.fluid() ? fluids : items).add(cell);
			}
		}
	}

	int at(double mx, double my) {
		for (Cell cell : cells) {
			if (cell.area.contains((int) mx, (int) my)) {
				return cell.index;
			}
		}
		return -1;
	}

	List<Rect2i> ghostSlots(boolean fluid) {
		return (fluid ? fluids : items).stream().map(Cell::area).toList();
	}

	int ghostIndex(int ghost, boolean fluid) {
		List<Cell> ghosts = fluid ? fluids : items;
		return ghost >= 0 && ghost < ghosts.size() ? ghosts.get(ghost).index : -1;
	}

	ItemStack selectedIcon() {
		for (Cell cell : cells) {
			if (cell.index == selected) {
				return cell.icon;
			}
		}
		return ItemStack.EMPTY;
	}

	int pages() {
		return pages;
	}

	int flip(int delta) {
		int next = Math.floorMod(page + delta, pages);
		return next * inputPage < inputs.size() ? inputs.get(next * inputPage) : outputs.get(next * outputPage);
	}

	void render(GuiGraphics g, Font font, int mx, int my) {
		OrbitalGeometry mesh = OrbitalGeometry.widget(g, 0);
		RecipeChrome.recipe(mesh, x, y, width, height);
		if (!fields.isEmpty()) {
			mesh.rect(x + 6, y + 20, width - 12, .6F, 0x565A8DAF);
			mesh.rect(x + 6, y + height - 27, width - 12, .6F, 0x565A8DAF);
			RecipeChrome.flow(mesh, mid - 9, centerY, 18, 18, OrbitalStyle.SIGNAL);
		}
		int hover = at(mx, my);
		for (Cell cell : cells) {
			Field field = fields.get(cell.index);
			Rect2i rect = cell.area;
			int sx = rect.getX();
			int sy = rect.getY();
			int size = rect.getWidth();
			boolean result = field.role() == Role.OUTPUT;
			RecipeChrome.Slot style = field.fluid() ? RecipeChrome.Slot.CATALYST
				: !result ? RecipeChrome.Slot.INPUT : field.number("chance", null) != null
				? RecipeChrome.Slot.CHANCE_OUTPUT : RecipeChrome.Slot.OUTPUT;
			RecipeChrome.slot(mesh, sx, sy, size, size, style);
			if (cell.index == hover || cell.index == selected) {
				int color = cell.index == selected ? OrbitalStyle.AMBER : OrbitalStyle.SIGNAL;
				mesh.frame(sx - .5F, sy - .5F, size + 1, size + 1, color);
				mesh.rect(sx + 1, sy + 1, size - 2, size - 2, color & 0xFFFFFF | 0x22000000);
			}
		}
		mesh.finish();
		if (fields.isEmpty()) {
			g.drawWordWrap(font, RecipeWorkbenchScreen.text("json_required"), x + 8, y + 12, width - 16, OrbitalStyle.MUTED);
			return;
		}
		String inputCount = side > 0 ? side + "x" + side : Integer.toString(inputs.size());
		label(g, font, "input", inputCount, x + 5, mid - x - 15);
		label(g, font, "output", Integer.toString(outputs.size()), mid - 4, x + width - mid - 1);
		if (pages > 1) {
			g.drawCenteredString(font, (page + 1) + "/" + pages, x + width / 2, y + height - 19, OrbitalStyle.MUTED);
		}
		for (Cell cell : cells) {
			drawCell(g, font, cell, fields.get(cell.index));
		}
	}

	private void label(GuiGraphics g, Font font, String suffix, String count, int left, int w) {
		Component name = Component.translatable("cfhcore.interface.recipe." + suffix)
			.append(Component.literal("  " + count).withColor(OrbitalStyle.MUTED & 0xFFFFFF));
		DSPButton.label(g, font, name, left, y + 12, w, 1, OrbitalStyle.SIGNAL, true);
	}

	private static void drawCell(GuiGraphics g, Font font, Cell cell, Field field) {
		Rect2i r = cell.area;
		int size = r.getWidth();
		g.pose().pushPose();
		float scale = Math.min(size > 27 ? 1.25F : 1F, (size - 2) / 16F);
		g.pose().translate(r.getX() + (size - 16 * scale) / 2, r.getY() + (size - 16 * scale) / 2, 0);
		g.pose().scale(scale, scale, 1);
		if (!cell.icon.isEmpty()) {
			g.renderItem(cell.icon, 0, 0);
		} else {
			String glyph = field.readOnly() ? "-" : field.item() == null ? "+" : field.fluid() ? "~" : "?";
			g.drawCenteredString(font, glyph, 8, 4, OrbitalStyle.MUTED);
		}
		g.pose().translate(0, 0, 220);
		if (field.item() != null && field.item().startsWith("#")) {
			g.drawString(font, "#", 0, 0, OrbitalStyle.AMBER);
		}
		String count = field.number("count", "1");
		if (!count.equals("1") && count.length() <= 2) {
			g.drawString(font, count, 17 - font.width(count), 9, OrbitalStyle.TEXT);
		}
		g.pose().popPose();
	}

	private record Cell(int index, Rect2i area, ItemStack icon) {
	}
}
