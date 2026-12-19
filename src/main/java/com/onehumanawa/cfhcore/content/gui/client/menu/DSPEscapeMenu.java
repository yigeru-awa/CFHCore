package com.onehumanawa.cfhcore.content.gui.client.menu;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import com.onehumanawa.cfhcore.content.gui.client.DSPButton;
import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.gui.client.Projection;
import com.onehumanawa.cfhcore.content.slate.quests.client.QuestsClient;

/** Escape menu and its secondary action page. Native buttons still own disconnect, reports, LAN and external links. */
public final class DSPEscapeMenu {
	private final Map<AbstractWidget, DSPButton.Skin> skins = new IdentityHashMap<>();
	private final List<Button> primary = new ArrayList<>();
	private final List<Button> secondary = new ArrayList<>();
	private boolean more;
	private int width;
	private int rowTop;
	private int pitch;
	private int rowHeight;
	private int logoY;
	private int logoWidth;
	private int buttonWidth;
	private int captionY;

	public void mount(Screen screen, int displayHeight, Consumer<Button> register) {
		skins.clear();
		primary.clear();
		secondary.clear();
		width = screen.width;
		int height = screen.height;
		if (width < 180 || height < 145) {
			return;
		}
		StringWidget caption = null;
		Button resume = null;
		Button options = null;
		Button mods = null;
		Button leave = null;
		for (GuiEventListener child : screen.children()) {
			if (child instanceof StringWidget label && label.getMessage().equals(screen.getTitle())) {
				caption = label;
			} else if (child instanceof Button button
					&& button.getMessage().getContents() instanceof TranslatableContents text) {
				switch (text.getKey()) {
					case "menu.returnToGame" -> resume = button;
					case "menu.options" -> options = button;
					case "fml.menu.mods" -> mods = button;
					case "menu.returnToMenu", "menu.disconnect" -> leave = button;
					case "gui.advancements", "gui.stats", "menu.sendFeedback", "menu.feedback", "menu.reportBugs", "menu.server_links",
						"menu.shareToLan", "menu.playerReporting" -> secondary.add(button);
					default -> { }
				}
			}
		}
		if (resume == null || options == null || leave == null || caption == null || secondary.isEmpty()) {
			secondary.clear();
			return;
		}
		Button book = Button.builder(Component.translatable("cfhcore.quests.title"),
			b -> QuestsClient.open(null, null)).build();
		register.accept(book);
		secondary.addFirst(book);
		DSPCanvasScaler canvas = DSPCanvasScaler.of(width, height, displayHeight);
		buttonWidth = Math.min(width - 20, Math.max(128, canvas.px(280)));
		pitch = Math.clamp(canvas.px(50), 14, Math.max(14, (height - 57) / (secondary.size() + 1)));
		rowHeight = Math.clamp(canvas.px(46), 13, pitch - 1);
		int maxRows = Math.max(secondary.size() + 1, mods == null ? 4 : 5);
		rowTop = Math.max(44, Math.min(height / 2 - canvas.px(30), height - 8 - pitch * maxRows));
		logoWidth = Math.min(Math.min(width - 16, Math.max(87, canvas.px(490))), Math.max(74, (rowTop - 23) * 3));
		logoY = Math.max(3, Math.min(height / 2 - canvas.px(300), rowTop - Math.round(logoWidth * .31F) - 16));
		captionY = rowTop - Math.max(8, Math.min(canvas.px(44), (rowTop - logoY - Math.round(logoWidth * .3F)) / 2));
		caption.visible = false;
		Button moreButton = Button.builder(Component.translatable("cfhcore.menu.more"),
			b -> switchPage(screen, true)).build();
		Button back = Button.builder(CommonComponents.GUI_BACK, b -> switchPage(screen, false)).build();
		register.accept(moreButton);
		register.accept(back);
		primary.add(resume);
		primary.add(options);
		if (mods != null) {
			primary.add(mods);
		}
		primary.add(moreButton);
		primary.add(leave);
		secondary.add(back);
		place(primary);
		place(secondary);
		showPage();
	}

	private void place(List<Button> row) {
		for (int i = 0; i < row.size(); i++) {
			Button b = row.get(i);
			b.setRectangle(buttonWidth, rowHeight, (width - buttonWidth) / 2, rowTop + pitch * i);
			b.setTabOrderGroup(i + 1);
			skins.put(b, DSPButton.Skin.ESCAPE);
		}
	}

	private void showPage() {
		primary.forEach(b -> b.visible = !more);
		secondary.forEach(b -> b.visible = more);
	}

	private void switchPage(Screen screen, boolean secondaryPage) {
		screen.clearFocus();
		more = secondaryPage;
		showPage();
		screen.setFocused(more ? secondary.getFirst() : primary.get(primary.size() - 2));
	}

	public void restoreVisibleFocus(Screen screen) {
		if (screen.getFocused() instanceof Button b && !b.visible && skins.containsKey(b)) {
			screen.setDragging(false);
			screen.clearFocus();
			screen.setFocused(more ? secondary.getFirst() : primary.get(primary.size() - 2));
		}
	}

	public boolean back(Screen screen) {
		if (more && !primary.isEmpty()) {
			switchPage(screen, false);
			return true;
		}
		return false;
	}

	public boolean mounted() {
		return !skins.isEmpty();
	}

	public DSPButton.Skin skin(AbstractWidget widget) {
		return skins.get(widget);
	}

	public boolean hiddenLeave() {
		return mounted() && more;
	}

	public void render(GuiGraphics g, Font font, int height) {
		DSPWindow.escape(g, width, height);
		float base = Math.min(height - 7, rowTop + pitch * (more ? secondary.size() : primary.size()) + 4);
		OrbitalGeometry light = OrbitalGeometry.widget(g, 0);
		Projection.emitter(light, width * .5F, base, buttonWidth, base - rowTop, 1F);
		light.finish();
		OrbitalTitle.logo(g, (width - logoWidth) / 2, logoY, logoWidth, .94F, 1F);
		DSPButton.label(g, font, Component.translatable(more ? "cfhcore.menu.more" : "cfhcore.menu.paused"), 4, captionY,
			width - 8, Math.max(.95F, rowHeight / 18F), DSPStyle.SIGNAL, true);
	}
}
