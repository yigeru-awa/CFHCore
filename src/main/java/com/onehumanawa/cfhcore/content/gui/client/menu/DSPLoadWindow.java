package com.onehumanawa.cfhcore.content.gui.client.menu;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.LevelSummary;

import com.onehumanawa.cfhcore.content.gui.client.DSPButton;
import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.menu.DSPCanvasScaler.Box;
import com.onehumanawa.cfhcore.content.gui.client.mixin.browser.OnlineServerEntryAccessor;
import com.onehumanawa.cfhcore.content.gui.client.mixin.browser.WorldListEntryAccessor;

/** The load-window composition wraps the live world/server list; it never opens a save or pings a server. */
public final class DSPLoadWindow {
	public interface Host {
		DSPLoadWindow cfhcore$browser();
	}

	private static final Component DETAILS = Component.translatable("cfhcore.menu.details");
	private static final Component PICK = Component.translatable("cfhcore.menu.select_entry");
	private final List<Button> actions = new ArrayList<>();
	private AbstractSelectionList<?> list;
	private Layout layout;

	public record Layout(Box listBox, Box details, int margin, int buttonHeight, int footerY, int gap) {
		public static Layout fit(DSPCanvasScaler c, boolean worlds) {
			if (c.width() < 240 || c.height() < 155) {
				return null;
			}
			int width = c.width();
			int height = c.height();
			int margin = Math.clamp(c.px(80), 6, width / 8);
			int gap = Math.max(4, c.px(30));
			int available = width - 2 * margin;
			int nativeList = (worlds ? 270 : 305) + 34;
			int inspector = Math.min(Math.max(107, c.px(520)), available - nativeList - gap);
			boolean split = inspector >= 107;
			int listWidth = available - (split ? inspector + gap : 0);
			int row = Math.clamp(c.px(40), 16, Math.max(16, height / 9));
			int footer = Math.min(height - (split ? row : 2 * row + 3) - 4,
				height - Math.max(row + 4, c.px(92)) - (split ? 0 : row + 3));
			int top = Math.max(32, c.px(120));
			int bodyHeight = footer - Math.max(5, c.px(26)) - top;
			Box main = new Box(margin, top, listWidth, bodyHeight);
			Box details = split ? new Box(main.right() + gap, top, inspector, bodyHeight) : null;
			return new Layout(main, details, margin, row, footer, Math.max(2, c.px(8)));
		}
	}

	public void mount(Screen screen, Minecraft client) {
		actions.clear();
		list = null;
		layout = null;
		boolean worlds = screen instanceof SelectWorldScreen;
		Layout frame = Layout.fit(DSPCanvasScaler.of(screen.width, screen.height, client.getWindow().getHeight()), worlds);
		if (frame == null) {
			return;
		}
		EditBox search = null;
		for (GuiEventListener child : screen.children()) {
			if (child instanceof WorldSelectionList || child instanceof ServerSelectionList) {
				list = (AbstractSelectionList<?>) child;
			} else if (child.getClass() == Button.class) {
				actions.add((Button) child);
			} else if (child instanceof EditBox edit) {
				search = edit;
			}
		}
		if (list == null || actions.size() != (worlds ? 6 : 7) || worlds && search == null) {
			actions.clear();
			return;
		}
		layout = frame;
		Box b = frame.listBox();
		list.updateSizeAndPosition(b.width(), b.height(), b.y());
		list.setX(b.x());
		list.setTabOrderGroup(1);
		if (search != null) {
			int w = Math.min(screen.width / 2 - frame.margin(), Math.max(100, b.width() / 3));
			int h = Math.min(20, frame.buttonHeight());
			search.setRectangle(w, h, screen.width - frame.margin() - w, (b.y() - h) / 2);
		}
		if (frame.details() != null) {
			row(actions.subList(1, actions.size() - 1), b.x(), frame.footerY(), b.width());
			Box d = frame.details();
			row(List.of(actions.getFirst(), actions.getLast()), d.x(), frame.footerY(), d.width());
		} else {
			int primary = worlds ? 2 : 3;
			row(actions.subList(0, primary), b.x(), frame.footerY(), b.width());
			row(actions.subList(primary, actions.size()), b.x(), frame.footerY() + frame.buttonHeight() + 3, b.width());
		}
	}

	private void row(List<Button> buttons, int x, int y, int width) {
		int gap = layout.gap();
		int free = width - gap * (buttons.size() - 1);
		for (int i = 0; i < buttons.size(); i++) {
			int left = free * i / buttons.size();
			int right = free * (i + 1) / buttons.size();
			buttons.get(i).setRectangle(right - left, layout.buttonHeight(), x + left + gap * i, y);
			buttons.get(i).setTabOrderGroup(2);
		}
	}

	public Layout layout() {
		return layout;
	}

	public boolean ownsList(Object widget) {
		return layout != null && list == widget;
	}

	public DSPButton.Skin skin(AbstractWidget widget) {
		return layout != null && actions.contains(widget) ? DSPButton.Skin.GLASS : null;
	}

	public void paint(GuiGraphics g, Font font, Screen screen) {
		DSPWindow.backdrop(g, screen.width, screen.height);
		if (layout == null) {
			return;
		}
		DSPWindow.well(g, layout.listBox());
		Box box = layout.details();
		if (box == null) {
			return;
		}
		DSPWindow.well(g, box);
		int pad = Math.clamp(box.width() / 12, 6, 18);
		int x = box.x() + pad;
		int w = box.width() - 2 * pad;
		int y = box.y() + pad;
		int size = Math.clamp(box.height() / 3, 28, Math.min(96, w));
		g.enableScissor(box.x(), box.y(), box.right(), box.bottom());
		try {
			DSPButton.label(g, font, DETAILS, x, y + 5, w, 1F, DSPStyle.MUTED, false);
			g.fill(x, y + 13, x + w, y + 14, DSPStyle.LINE_SOFT);
			Object entry = list.getSelected();
			if (entry instanceof WorldListEntryAccessor world) {
				LevelSummary summary = world.cfhcore$getSummary();
				details(g, font, x, y + 20, w, size, world.cfhcore$getIcon().textureLocation(),
					Component.literal(summary.getLevelName()), summary.getInfo());
			} else if (entry instanceof ServerSelectionList.OnlineServerEntry online) {
				ServerData data = online.getServerData();
				ResourceLocation icon = ((OnlineServerEntryAccessor) online).cfhcore$getIcon().textureLocation();
				Component description = data.motd == null ? Component.empty() : data.motd;
				if (data.status != null && !data.status.getString().isEmpty()) {
					description = description.copy().append("\n").append(data.status);
				}
				details(g, font, x, y + 20, w, size, icon, Component.literal(data.name), description);
			} else if (entry instanceof ServerSelectionList.NetworkServerEntry lan) {
				details(g, font, x, y + 20, w, size, null, Component.translatable("lanServer.title"),
					Component.literal(lan.getServerData().getMotd()));
			} else {
				g.drawWordWrap(font, PICK, x, y + 22, w, DSPStyle.MUTED);
			}
		} finally {
			g.disableScissor();
		}
	}

	private static void details(GuiGraphics g, Font font, int x, int y, int w, int size, ResourceLocation icon,
			Component name, Component info) {
		if (icon != null) {
			g.blit(icon, x, y, size, size, 0, 0, 64, 64, 64, 64);
			y += size + 8;
		}
		DSPButton.label(g, font, name, x, y + 5, w, 1.16F, DSPStyle.TEXT, false);
		g.drawWordWrap(font, info, x, y + 16, w, DSPStyle.TEXT);
	}
}
