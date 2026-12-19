package com.onehumanawa.cfhcore.content.gui.client.menu;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import com.mojang.logging.LogUtils;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;

import com.onehumanawa.cfhcore.content.gui.client.DSPButton;
import com.onehumanawa.cfhcore.content.gui.client.menu.DSPCanvasScaler.Box;

/** Keeps the logo, action labels and native hit targets on the same responsive grid. */
public final class DSPMainMenu {
	private final Map<AbstractWidget, DSPButton.Skin> skins = new IdentityHashMap<>();
	private Layout layout;
	private CompletableFuture<List<LevelSummary>> scan;
	private String recentId;
	private Button resume;
	private Button held;

	/** A main-menu pointer gesture commits on release so the pressed label can actually be displayed. */
	public boolean press(Screen screen, Minecraft client, double x, double y, int button) {
		if (button != 0) {
			return false;
		}
		held = null;
		if (!(screen.getChildAt(x, y).orElse(null) instanceof Button b)) {
			return false;
		}
		DSPButton.Skin skin = skins.get(b);
		if (skin != DSPButton.Skin.TITLE && skin != DSPButton.Skin.TITLE_BADGE) {
			return false;
		}
		held = b;
		screen.setFocused(b);
		screen.setDragging(true);
		b.playDownSound(client.getSoundManager());
		return true;
	}

	public boolean release(Screen screen, double x, double y, int button) {
		if (button != 0 || held == null) {
			return false;
		}
		Button b = held;
		held = null;
		screen.setDragging(false);
		if (b.isMouseOver(x, y) && screen.getFocused() == b) {
			b.onClick(x, y, button);
		}
		return true;
	}

	public void cancelPress() {
		held = null;
	}

	public record Layout(int left, int top, int width, int rowHeight, int pitch,
			int logoX, int logoY, int logoWidth, int toolsX, int toolsY) {
		public static Layout fit(DSPCanvasScaler c, boolean demo) {
			int rows = demo ? 4 : 7;
			if (c.width() < 200 || c.height() < 165) {
				return null;
			}
			int h = c.height();
			int w = c.width();
			int left = Math.max(10, Math.round(w * .074F));
			int logoY = Math.max(5, Math.round(h * .057F));
			int logoWidth = Math.min(Math.max(83, c.px(530)), Math.min(w * 42 / 100, h / 2));
			int width = Math.min(w - left - 8, Math.max(116, Math.round(logoWidth * .91F)));
			int logoX = left + (width - logoWidth) / 2;
			int afterLogo = logoY + Math.round(logoWidth * .31F);
			int margin = Math.min(44, h / 6);
			int top = Math.max(afterLogo + 3, Math.min(Math.round(h * .30F), h - margin - 15 * rows));
			int pitch = Math.min(Math.max(16, c.px(72)), (h - margin - top) / rows);
			if (pitch < 13) {
				return null;
			}
			int rowHeight = Math.min(pitch - 1, Math.max(14, c.px(57)));
			return new Layout(left, top, width, rowHeight, pitch, logoX, logoY, logoWidth, w - 50, Math.max(4, c.px(35)));
		}

		public Box row(int index) {
			return new Box(left, top + pitch * index, width, rowHeight);
		}
	}

	public void mount(Screen screen, Minecraft client, Consumer<Button> register) {
		skins.clear();
		held = null;
		resume = null;
		recentId = null;
		boolean demo = client.isDemo();
		layout = Layout.fit(DSPCanvasScaler.of(screen.width, screen.height, client.getWindow().getHeight()), demo);
		if (layout == null) {
			return;
		}
		for (GuiEventListener child : screen.children()) {
			if (!(child instanceof AbstractWidget widget)
					|| !(widget.getMessage().getContents() instanceof TranslatableContents text)) {
				continue;
			}
			String key = text.getKey();
			int row = switch (key) {
				case "menu.singleplayer" -> 2;
				case "menu.multiplayer" -> 3;
				case "fml.menu.mods" -> 4;
				case "menu.options" -> demo ? 2 : 5;
				case "menu.quit" -> demo ? 3 : 6;
				case "menu.playdemo" -> 0;
				case "menu.resetdemo" -> 1;
				default -> -1;
			};
			if (row >= 0) {
				if (key.equals("menu.singleplayer")) {
					widget.setMessage(Component.translatable("cfhcore.menu.load_world"));
				}
				place(widget, row, key.equals("fml.menu.mods") ? DSPButton.Skin.TITLE_BADGE : DSPButton.Skin.TITLE);
			} else if (key.equals("options.language") || key.equals("options.accessibility")) {
				int slot = key.equals("options.language") ? 0 : 1;
				widget.setRectangle(20, 20, layout.toolsX() + 23 * slot, layout.toolsY());
				widget.setTabOrderGroup(20 + slot);
				skins.put(widget, DSPButton.Skin.UTILITY);
			} else {
				widget.setTabOrderGroup(30);
			}
		}
		if (!demo) {
			Button create = Button.builder(Component.translatable("cfhcore.menu.new_game"),
				b -> CreateWorldScreen.openFresh(client, screen)).build();
			register.accept(create);
			place(create, 0, DSPButton.Skin.TITLE);
			Button current = Button.builder(Component.translatable("cfhcore.menu.continue"), b -> {
				if (recentId != null && client.screen == screen) {
					b.active = false;
					client.createWorldOpenFlows().openWorld(recentId, () -> client.setScreen(screen));
				}
			}).build();
			current.active = false;
			register.accept(current);
			place(current, 1, DSPButton.Skin.TITLE);
			resume = current;
			refreshRecent(client, current);
		}
	}

	private void place(AbstractWidget widget, int row, DSPButton.Skin skin) {
		Box box = layout.row(row);
		widget.setRectangle(box.width(), box.height(), box.x(), box.y());
		widget.setTabOrderGroup(1 + row);
		skins.put(widget, skin);
	}

	private void refreshRecent(Minecraft client, Button current) {
		if (scan == null || scan.isDone()) {
			LevelStorageSource source = client.getLevelSource();
			scan = CompletableFuture.supplyAsync(source::findLevelCandidates, Util.backgroundExecutor())
				.thenCompose(source::loadLevelSummaries);
		}
		scan.whenCompleteAsync((levels, error) -> {
			if (resume != current) {
				return;
			}
			if (error != null) {
				LogUtils.getLogger().warn("Recent world unavailable; the world browser is still available", error);
			}
			// The native source sorts newest first. Never silently substitute a different world for an unusable latest save.
			LevelSummary last = error == null && !levels.isEmpty() ? levels.getFirst() : null;
			current.active = last != null && last.getClass() == LevelSummary.class && last.primaryActionActive();
			recentId = current.active ? last.getLevelId() : null;
			current.setTooltip(Tooltip.create(current.active ? Component.literal(last.getLevelName())
				: Component.translatable("cfhcore.menu.no_recent_world")));
		}, client);
	}

	public Layout layout() {
		return layout;
	}

	public DSPButton.Skin skin(AbstractWidget widget) {
		return skins.get(widget);
	}
}
