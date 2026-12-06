package com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;

/** Read-only native recipe display. Category metadata is independent of the optional sample layout. */
public final class CategoryPreviewScreen extends Screen {
	private final Screen parent;
	private final ViewerCategory category;
	private Layout layout;
	private boolean previewFailed;
	private boolean showIcon = true;

	public interface Layout {
		int width();
		int height();
		void draw(GuiGraphics graphics, int mouseX, int mouseY, float delta);
		default void tick() { }
	}

	private CategoryPreviewScreen(Screen parent, ViewerCategory category) {
		super(category.title().copy().append(" / " + category.source()));
		this.parent = parent;
		this.category = category;
		try {
			layout = category.preview().get();
		} catch (RuntimeException ex) {
			previewFailed(ex);
		}
	}

	public static void open(Screen parent, ViewerCategory category) {
		if (category != null) {
			Minecraft.getInstance().setScreen(new CategoryPreviewScreen(parent, category));
		}
	}

	@Override
	protected void init() {
		addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
			.bounds(width / 2 - 40, height - 26, 80, 20).build());
	}

	@Override
	public void tick() {
		if (layout != null) {
			try {
				layout.tick();
			} catch (RuntimeException ex) {
				previewFailed(ex);
			}
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		int panelWidth = Math.min(384, width - 12);
		int left = (width - panelWidth) / 2;
		OrbitalStyle.panel(graphics, left, 6, panelWidth, 38);
		if (showIcon) {
			try {
				category.icon().draw(graphics, left + 8, 13, delta);
			} catch (RuntimeException ex) {
				showIcon = false;
				CFHCore.LOGGER.debug("Could not draw the icon for category {}", category.id(), ex);
			}
		}
		int textLeft = left + 32;
		drawLine(graphics, title.getString(), textLeft, 11, panelWidth - 40, OrbitalStyle.TEXT);
		drawLine(graphics, category.id().toString(), textLeft, 22, panelWidth - 40, OrbitalStyle.AMBER);
		drawLine(graphics, category.definition(), textLeft, 33, panelWidth - 40, OrbitalStyle.MUTED);
		int bodyTop = 50;
		int bodyBottom = height - 32;
		if (layout == null || layout.width() < 1 || layout.height() < 1) {
			graphics.drawWordWrap(font, Component.translatable(previewFailed ? "cfhcore.workbench.preview.unavailable"
				: "cfhcore.workbench.preview.empty"), left + 8, bodyTop + 5, panelWidth - 16, OrbitalStyle.MUTED);
			return;
		}
		float scale = Math.min(1F, Math.min((width - 16F) / layout.width(), (bodyBottom - bodyTop - 6F) / layout.height()));
		if (scale <= 0F) {
			return;
		}
		int x = (int) ((width - layout.width() * scale) / 2F);
		int y = (int) ((bodyTop + bodyBottom - layout.height() * scale) / 2F);
		graphics.enableScissor(4, bodyTop, width - 4, bodyBottom);
		graphics.pose().pushPose();
		try {
			graphics.pose().translate(x, y, 0);
			graphics.pose().scale(scale, scale, 1);
			OrbitalStyle.panel(graphics, -3, -3, layout.width() + 6, layout.height() + 6);
			layout.draw(graphics, (int) ((mouseX - x) / scale), (int) ((mouseY - y) / scale), delta);
		} catch (RuntimeException ex) {
			previewFailed(ex);
		} finally {
			graphics.pose().popPose();
			graphics.disableScissor();
		}
	}

	private void drawLine(GuiGraphics graphics, String text, int x, int y, int available, int color) {
		graphics.drawString(font, font.plainSubstrByWidth(text, available), x, y, color, false);
	}

	private void previewFailed(RuntimeException ex) {
		CFHCore.LOGGER.warn("Could not display a recipe in category {}", category.id(), ex);
		layout = null;
		previewFailed = true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
