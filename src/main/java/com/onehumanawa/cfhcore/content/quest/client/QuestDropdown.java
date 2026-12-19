package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;

/** Modal drop-down anchored to a native control. The search and rows use native focus/narration. */
public final class QuestDropdown extends Screen {
	private static final int ROW = 20;
	private final Screen parent;
	private final int anchorX, anchorY, anchorWidth;
	private final List<Choice> options;
	private final Consumer<Choice> onPick;
	private final List<String> keywords;
	private int x, y, panelWidth, visibleRows, offset;
	private List<Choice> filtered = List.of();
	private final List<Button> rows = new ArrayList<>();
	private EditBox search;
	private Button up, down;

	public QuestDropdown(Screen parent, int anchorX, int anchorY, int anchorWidth, Component title,
			List<Choice> options, Consumer<Choice> onPick) {
		super(title);
		this.parent = parent;
		this.anchorX = anchorX;
		this.anchorY = anchorY;
		this.anchorWidth = anchorWidth;
		this.options = options;
		this.onPick = onPick;
		this.keywords = options.stream().map(choice -> (choice.searchKey() + " " + choice.label().getString())
			.toLowerCase(Locale.ROOT)).toList();
	}

	@Override
	protected void init() {
		String query = search == null ? "" : search.getValue();
		panelWidth = Math.min(width - 12, Math.max(anchorWidth, 198));
		x = Mth.clamp(anchorX, 6, width - panelWidth - 6);
		int below = (height - anchorY - 4 - 58) / ROW;
		int above = (anchorY - 17 - 4 - 58) / ROW;
		boolean opensAbove = above > below && below < 3;
		int room = opensAbove ? above : below;
		visibleRows = Mth.clamp(room >= 2 ? room : (height - 66) / ROW, 1, 8);
		y = Mth.clamp(opensAbove ? anchorY - 17 - panelHeight() : anchorY, 4, Math.max(4, height - panelHeight() - 4));
		search = addRenderableWidget(new EditBox(font, x + 6, y + 18, panelWidth - 12, 16,
			Component.translatable("cfhcore.quests.find")));
		search.setMaxLength(128);
		search.setHint(Component.translatable("cfhcore.quests.find"));
		search.setValue(query);
		rows.clear();
		for (int i = 0; i < visibleRows; i++) {
			int row = i;
			rows.add(addRenderableWidget(Button.builder(Component.empty(), button -> pick(offset + row))
				.bounds(x + 6, y + 38 + i * ROW, panelWidth - 12, ROW - 1).build()));
		}
		int footer = y + 39 + visibleRows * ROW;
		up = addRenderableWidget(Button.builder(Component.literal("<"), button -> scroll(-visibleRows))
			.bounds(x + 6, footer, 20, 14).build());
		down = addRenderableWidget(Button.builder(Component.literal(">"), button -> scroll(visibleRows))
			.bounds(x + panelWidth - 26, footer, 20, 14).build());
		search.setResponder(value -> {
			offset = 0;
			filter(value);
		});
		filter(query);
		setInitialFocus(search);
	}

	private int panelHeight() {
		return 58 + visibleRows * ROW;
	}

	private void filter(String query) {
		String[] terms = query.trim().toLowerCase(Locale.ROOT).split("\\s+");
		filtered = IntStream.range(0, options.size()).filter(index -> {
			for (String term : terms) {
				if (!keywords.get(index).contains(term)) {
					return false;
				}
			}
			return true;
		}).mapToObj(options::get).toList();
		scroll(0);
	}

	private void scroll(int delta) {
		offset = Mth.clamp(offset + delta, 0, Math.max(0, filtered.size() - visibleRows));
		for (int i = 0; i < rows.size(); i++) {
			Button row = rows.get(i);
			row.visible = row.active = offset + i < filtered.size();
			if (row.visible) {
				Choice choice = filtered.get(offset + i);
				Component label = choice.label();
				int pad = choice.icon().isEmpty() ? 0 : 19;
				row.setX(x + 6 + pad);
				row.setWidth(panelWidth - 12 - pad);
				row.setMessage(Component.literal(font.plainSubstrByWidth(label.getString(), row.getWidth() - 10)));
				row.setTooltip(Tooltip.create(label));
			} else if (getFocused() == row) {
				setFocused(search);
			}
		}
		up.active = offset > 0;
		down.active = offset + visibleRows < filtered.size();
	}

	private void pick(int index) {
		if (index < filtered.size()) {
			Choice choice = filtered.get(index);
			onClose();
			onPick.accept(choice);
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 && (mx < x || mx >= x + panelWidth || my < y || my >= y + panelHeight())) {
			onClose();
			return true;
		}
		// Item icons occupy the leading gutter outside the native text buttons.
		if (button == 0 && mx >= x + 6) {
			for (int i = 0; i < rows.size(); i++) {
				Button row = rows.get(i);
				if (row.visible && row.active && mx < row.getX() && my >= row.getY() && my < row.getY() + row.getHeight()) {
					pick(offset + i);
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (dy != 0) {
			scroll(dy > 0 ? -1 : 1);
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		GuiEventListener focused = getFocused();
		if (focused == search && key == GLFW.GLFW_KEY_ENTER) {
			pick(offset);
			return true;
		}
		if (key == GLFW.GLFW_KEY_PAGE_DOWN || key == GLFW.GLFW_KEY_PAGE_UP) {
			scroll(key == GLFW.GLFW_KEY_PAGE_DOWN ? visibleRows : -visibleRows);
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}

	@Override
	public void resize(Minecraft client, int width, int height) {
		parent.resize(client, width, height);
		super.resize(client, width, height);
	}

	@Override
	public void render(GuiGraphics graphics, int mx, int my, float delta) {
		// Keep the entire parent, including its raised sheet, item counts and buttons,
		// behind the picker. Native text fields and tooltips retain their normal depth.
		graphics.pose().pushPose();
		try {
			graphics.pose().translate(0, 0, -600);
			parent.render(graphics, -1, -1, delta);
			graphics.flush();
		} finally {
			graphics.pose().popPose();
		}
		super.render(graphics, mx, my, delta);
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mx, int my, float delta) {
		graphics.fill(0, 0, width, height, 0x9A101720);
		graphics.flush();
		OrbitalStyle.panel(graphics, x, y, panelWidth, panelHeight());
		graphics.drawString(font, title, x + 6, y + 6, OrbitalStyle.TEXT, false);
		for (int i = 0; i < rows.size() && offset + i < filtered.size(); i++) {
			ItemStack icon = filtered.get(offset + i).icon();
			if (!icon.isEmpty()) {
				graphics.renderItem(icon, x + 7, y + 39 + i * ROW);
			}
		}
		if (filtered.isEmpty()) {
			graphics.drawCenteredString(font, Component.translatable("cfhcore.quests.none"),
				x + panelWidth / 2, y + 43, OrbitalStyle.MUTED);
		}
		String count = filtered.isEmpty() ? "0" : (offset + 1) + "-" + Math.min(offset + visibleRows, filtered.size())
			+ " / " + filtered.size();
		graphics.drawCenteredString(font, count, x + panelWidth / 2, y + 42 + visibleRows * ROW, OrbitalStyle.MUTED);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	public record Choice(Component label, String searchKey, int index, ItemStack icon) {
		public Choice(Component label, String searchKey, int index) {
			this(label, searchKey, index, ItemStack.EMPTY);
		}
	}
}
