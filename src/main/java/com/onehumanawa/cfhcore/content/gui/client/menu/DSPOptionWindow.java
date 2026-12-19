package com.onehumanawa.cfhcore.content.gui.client.menu;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.LockIconButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundSource;

import com.onehumanawa.cfhcore.compat.iris.client.IrisShaderMenu;
import com.onehumanawa.cfhcore.content.gui.client.DSPButton;
import com.onehumanawa.cfhcore.content.gui.client.DSPMainMenuButton;
import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.gui.client.menu.DSPCanvasScaler.Box;

/** Five live option pages. The game owns each value, its tooltip, persistence and its advanced settings screen. */
public final class DSPOptionWindow {
	private enum Page {
		DISPLAY("display"), AUDIO("audio"), CONTROLS("controls"), GAME("game"), INTERFACE("interface");

		final Component label;

		Page(String id) {
			label = Component.translatable("cfhcore.menu.tab." + id);
		}
	}

	private record Original(AbstractWidget widget, int width, int height, boolean visible) { }
	private static final Page[] PAGES = Page.values();

	private final List<Original> original = new ArrayList<>();
	private final List<AbstractWidget> added = new ArrayList<>();
	private final Map<AbstractWidget, DSPButton.Skin> skins = new IdentityHashMap<>();
	private final Map<Page, List<AbstractWidget>> rows = new EnumMap<>(Page.class);
	private final Map<Page, Button> tabs = new EnumMap<>(Page.class);
	private Page selected = Page.DISPLAY;
	private AbstractWidget lock;
	private AbstractWidget difficulty;
	private Box well;
	private int tabWidth;
	private int ruleY;
	private int controlsRight;
	private float indicator;
	private long lastMillis;

	public Consumer<AbstractWidget> capture(Consumer<AbstractWidget> register) {
		original.clear();
		return widget -> {
			original.add(new Original(widget, widget.getWidth(), widget.getHeight(), widget.visible));
			register.accept(widget);
		};
	}

	/** Restore dimensions before the stock layout measures; do not change any native enabled state. */
	public void reset(Screen screen, Consumer<AbstractWidget> remove) {
		if (added.contains(screen.getFocused())) {
			screen.clearFocus();
		}
		added.forEach(remove);
		added.clear();
		tabs.clear();
		rows.clear();
		skins.clear();
		well = null;
		lock = null;
		difficulty = null;
		for (Original c : original) {
			c.widget.setSize(c.width, c.height);
			c.widget.visible = c.visible;
		}
	}

	private static Page category(String key) {
		return switch (key) {
			case "options.video" -> Page.DISPLAY;
			case "options.sounds" -> Page.AUDIO;
			case "options.controls" -> Page.CONTROLS;
			case "options.online", "options.skinCustomisation", "options.telemetry" -> Page.GAME;
			case "options.language", "options.chat", "options.resourcepack",
				"options.accessibility", "options.credits_and_attribution" -> Page.INTERFACE;
			default -> null;
		};
	}

	public void mount(Screen screen, Minecraft client, Consumer<AbstractWidget> register) {
		if (screen.width < 235 || screen.height < 165 || original.size() < 14) {
			return;
		}
		for (Page p : PAGES) {
			rows.put(p, new ArrayList<>());
		}
		AbstractWidget title = null;
		AbstractWidget done = null;
		for (Original c : original) {
			AbstractWidget w = c.widget;
			String key = w.getMessage().getContents() instanceof TranslatableContents t ? t.getKey() : "";
			Page group = category(key);
			if (w instanceof StringWidget) {
				title = w;
			} else if (key.equals("gui.done")) {
				done = w;
			} else if (w instanceof AbstractSliderButton) {
				rows.get(Page.DISPLAY).addFirst(w);
			} else if (w instanceof LockIconButton) {
				lock = w;
			} else if (w instanceof CycleButton<?>) {
				difficulty = w;
				rows.get(Page.GAME).addFirst(w);
			} else if (group != null) {
				rows.get(group).add(w);
			} else {
				return; // Unexpected native layout: keep it intact.
			}
		}
		if (title == null || done == null || rows.get(Page.DISPLAY).isEmpty()) {
			return;
		}
		DSPCanvasScaler canvas = DSPCanvasScaler.of(screen.width, screen.height, client.getWindow().getHeight());
		int margin = Math.clamp(canvas.px(80), 8, screen.width / 8);
		ruleY = Math.clamp(canvas.px(142), 42, screen.height / 3);
		int footer = Math.clamp(canvas.px(100), 30, screen.height / 4);
		int y = ruleY + Math.max(5, canvas.px(18));
		well = new Box(margin, y, screen.width - margin * 2, screen.height - y - footer);
		tabWidth = Math.min(Math.max(42, canvas.px(160)), well.width() / PAGES.length);
		int tabHeight = Math.max(14, canvas.px(36));
		title.visible = false;
		for (Page p : PAGES) {
			Button tab = Button.builder(p.label, b -> select(screen, p)).build();
			tab.setRectangle(tabWidth, tabHeight, margin + p.ordinal() * tabWidth, ruleY - tabHeight);
			tab.setTabOrderGroup(1);
			tabs.put(p, tab);
			add(tab, register);
		}
		Options o = client.options;
		quick(Page.DISPLAY, o.gamma().createButton(o), register);
		quick(Page.DISPLAY, o.enableVsync().createButton(o), register);
		if (IrisShaderMenu.isAvailable()) {
			Component packs = Component.translatable("cfhcore.lighting.iris");
			quick(Page.DISPLAY, Button.builder(packs, button -> {
				Screen selector = IrisShaderMenu.create(screen);
				client.setScreen(selector != null ? selector : new AlertScreen(() -> client.setScreen(screen),
						packs, Component.translatable("cfhcore.lighting.iris_unavailable")));
			}).build(), register);
		}
		quick(Page.AUDIO, o.showSubtitles().createButton(o), register);
		quick(Page.AUDIO, o.getSoundSourceOptionInstance(SoundSource.MUSIC).createButton(o), register);
		quick(Page.AUDIO, o.getSoundSourceOptionInstance(SoundSource.MASTER).createButton(o), register);
		quick(Page.CONTROLS, o.invertYMouse().createButton(o), register);
		quick(Page.CONTROLS, o.sensitivity().createButton(o), register);
		quick(Page.GAME, o.autoJump().createButton(o), register);
		int doneW = Math.min(well.width(), Math.max(60, canvas.px(140)));
		int doneH = Math.clamp(canvas.px(40), 15, footer - 4);
		done.setRectangle(doneW, doneH, well.right() - doneW, well.bottom() + (footer - doneH) / 2);
		done.setTabOrderGroup(3);
		skins.put(done, DSPButton.Skin.GLASS);
		for (List<AbstractWidget> widgets : rows.values()) {
			arrange(widgets, canvas);
		}
		indicator = selected.ordinal();
		lastMillis = Util.getMillis();
		select(screen, selected);
	}

	private void quick(Page page, AbstractWidget widget, Consumer<AbstractWidget> register) {
		rows.get(page).addFirst(widget);
		add(widget, register);
	}

	private void add(AbstractWidget widget, Consumer<AbstractWidget> register) {
		added.add(widget);
		register.accept(widget);
	}

	private void arrange(List<AbstractWidget> controls, DSPCanvasScaler canvas) {
		int pad = Math.clamp(canvas.px(28), 4, Math.max(4, well.height() / 10));
		int pitch = Math.max(12, Math.min(Math.max(20, canvas.px(55)),
			(well.height() - 2 * pad) / Math.max(1, controls.size())));
		int height = Math.min(pitch - 2, Math.max(16, canvas.px(40)));
		int width = Math.min(well.width() - 2 * pad, Math.max(168, canvas.px(600)));
		controlsRight = well.x() + pad + width;
		for (int i = 0; i < controls.size(); i++) {
			AbstractWidget w = controls.get(i);
			int y = well.y() + pad + i * pitch;
			int rowWidth = width;
			if (w == difficulty && lock != null) {
				lock.setRectangle(height, height, well.x() + pad + width - height, y);
				rowWidth -= height + 2;
				lock.setTabOrderGroup(2);
			}
			w.setRectangle(rowWidth, height, well.x() + pad, y);
			w.setTabOrderGroup(2);
			skins.put(w, DSPButton.Skin.GLASS);
		}
	}

	private void select(Screen screen, Page page) {
		selected = page;
		for (Page p : PAGES) {
			boolean active = p == page;
			for (AbstractWidget w : rows.get(p)) {
				w.visible = active;
			}
			skins.put(tabs.get(p), active ? DSPButton.Skin.SELECTED_TAB : DSPButton.Skin.TAB);
		}
		if (lock != null) {
			lock.visible = page == Page.GAME;
		}
		if (screen.getFocused() instanceof AbstractWidget w && !w.visible) {
			screen.clearFocus();
			screen.setFocused(tabs.get(page));
		}
	}

	public DSPButton.Skin skin(AbstractWidget widget) {
		return skins.get(widget);
	}

	public void paint(GuiGraphics g, Font font, Screen screen, Minecraft client) {
		DSPWindow.backdrop(g, screen.width, screen.height);
		if (well == null) {
			return;
		}
		long now = Util.getMillis();
		float dt = Math.clamp((now - lastMillis) * .001F, 0F, .25F);
		lastMillis = now;
		boolean reducedMotion = client.options.screenEffectScale().get() == 0D || client.options.highContrast().get();
		indicator = reducedMotion ? selected.ordinal() : DSPMainMenuButton.approach(indicator, selected.ordinal(), 18F, dt);
		DSPWindow.well(g, well);
		DSPWindow.orbit(g, well, controlsRight, indicator);
		DSPButton.label(g, font, screen.getTitle(), well.x(), (ruleY - tabs.get(selected).getHeight()) / 2F,
			well.width(), Math.max(1.15F, ruleY / 33F), DSPStyle.TEXT, false);
		int x = well.x() + Math.round(indicator * tabWidth);
		var light = OrbitalGeometry.widget(g, 0);
		light.beam(well.x(), ruleY, well.width(), 1, DSPStyle.TAB_RULE);
		light.glow(x + tabWidth * .5F, ruleY, tabWidth * .53F, 6, 0x4381F6FF);
		light.beam(x, ruleY, tabWidth, 1.5F, DSPStyle.SIGNAL);
		light.finish();
	}
}
