package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/** Renders the measured menu materials on the native widget, including its real hover and focus state. */
public final class DSPButton {
	public enum Skin { TITLE, TITLE_BADGE, UTILITY, ESCAPE, GLASS, TAB, SELECTED_TAB }

	private DSPButton() {
	}

	public static void draw(GuiGraphics g, AbstractWidget button, Skin skin, DSPMainMenuButton motion, float fade, boolean icon) {
		Minecraft mc = Minecraft.getInstance();
		boolean focus = button.isFocused() && mc.getLastInputType().isKeyboard();
		boolean over = button.active && (button.isHovered() || focus);
		// MouseHandler.isLeftPressed() tracks world input, not events consumed by a Screen.
		boolean down = over && button.isHovered() && mc.screen != null && mc.screen.isDragging()
			&& mc.screen.getFocused() == button;
		boolean highContrast = mc.options.highContrast().get();
		motion.frame(Util.getMillis(), over, down, mc.options.screenEffectScale().get() == 0D || highContrast);
		int x = button.getX();
		int y = button.getY();
		int w = button.getWidth();
		int h = button.getHeight();
		if (fade <= .015F || w <= 0 || h <= 0) {
			return;
		}
		float cy = y + h * .5F;
		int ink = button.active ? DSPStyle.TEXT : 0xBE8A9EAF;
		int inset = 4;
		float scale = 1F;
		boolean left = false;
		OrbitalGeometry mesh = OrbitalGeometry.widget(g, 0);
		if (skin == Skin.TITLE || skin == Skin.TITLE_BADGE) {
			float wash = motion.wash();
			float bar = motion.bar();
			float cut = h * .22F;
			float stroke = Math.max(.65F, h * .026F);
			float backing = highContrast ? 1F : g.guiWidth() < g.guiHeight() ? .82F + .15F * wash : .41F + .51F * wash;
			mesh.instrument(x, y, w, h, cut, stroke, DSPStyle.fade(DSPStyle.SIGNAL, fade * (.085F + wash * .61F)),
				DSPStyle.fade(0xFF17334A, fade * backing), DSPStyle.fade(0xFF071526, fade * backing));
			if (bar > .001F || focus) {
				int light = DSPStyle.fade(DSPStyle.BAR, fade * (focus ? 1F : bar));
				mesh.rect(x, y + cut, stroke * 2, h - cut, light);
				mesh.line(x + stroke, y + cut, x + cut, y + stroke, stroke * 1.6F, light);
				mesh.rect(x, y + h - stroke, w * .65F * bar, stroke, light);
				if (focus || highContrast) {
					mesh.frame(x, y, w, h, light);
				}
			}
			int iconColor = !button.active ? ink : over ? DSPStyle.BAR : DSPStyle.SIGNAL;
			TitleGlyph.draw(mesh, button.getMessage(), x + h * .68F, cy, h, DSPStyle.fade(iconColor, fade));
			inset = Math.round(h * (1.30F + bar * .13F));
			scale = Math.max(.95F, h * .43F / mc.font.lineHeight) * motion.type() / .6F;
			left = true;
		} else if (skin == Skin.TAB || skin == Skin.SELECTED_TAB || skin == Skin.UTILITY) {
			if (skin == Skin.SELECTED_TAB) {
				mesh.gradient(x, y, w, h, 0x008DEBFF, DSPStyle.fade(0x328DEBFF, fade));
				ink = DSPStyle.SIGNAL;
			}
			mesh.rect(x, y, w, h, DSPStyle.fade(DSPStyle.WASH, motion.wash() * fade * .12F));
			if (focus) {
				mesh.frame(x + 1, y + 1, w - 2, h - 2, DSPStyle.fade(DSPStyle.BAR, fade));
			}
			if (skin == Skin.TAB && !over) {
				ink = DSPStyle.MUTED;
			}
		} else {
			int fill = glass(button.active, down, motion.wash());
			CommandControls.plate(mesh, x, y, w, h, fill, button.active, over, fade);
			if (focus || highContrast && over) {
				mesh.frame(x, y, w, h, DSPStyle.fade(DSPStyle.BAR, fade));
			}
		}
		mesh.finish();
		if (!icon) {
			int end = skin == Skin.TITLE_BADGE ? Math.max(17, h / 2 + 10) : inset;
			if (skin == Skin.ESCAPE && CommandControls.role(button.getMessage(), false, false) == CommandControls.Role.DEPARTURE) {
				end = 18;
			}
			label(g, mc.font, button.getMessage(), x + inset, cy, w - inset - end, scale, DSPStyle.fade(ink, fade), !left);
		}
	}

	static int glass(boolean active, boolean pressed, float hover) {
		if (!active) {
			return 0x38000000;
		}
		int target = pressed ? DSPStyle.CONTROL_DOWN : DSPStyle.CONTROL_OVER;
		int base = DSPStyle.CONTROL >>> 24;
		int opacity = base + Math.round(((target >>> 24) - base) * Math.clamp(hover, 0F, 1F));
		return DSPStyle.CONTROL & 0xFFFFFF | opacity << 24;
	}

	/** Draw the real option value on the native eight-pixel handle interval. Input remains with AbstractSliderButton. */
	public static void slider(GuiGraphics g, AbstractWidget widget, double value, float fade) {
		if (fade <= .015F || widget.getWidth() < 8 || widget.getHeight() < 4) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		boolean focus = widget.isFocused() && mc.getLastInputType().isKeyboard();
		boolean over = widget.active && (widget.isHovered() || focus);
		int x = widget.getX();
		int y = widget.getY();
		int w = widget.getWidth();
		int h = widget.getHeight();
		float cy = y + h - 3F;
		float offset = (float) (Math.clamp(value, 0D, 1D) * (w - 8));
		OrbitalGeometry mesh = OrbitalGeometry.widget(g, 0);
		mesh.instrument(x, y, w, h, 2.5F, .65F, DSPStyle.fade(DSPStyle.LINE_SOFT, fade),
			DSPStyle.fade(DSPStyle.PANEL, fade), DSPStyle.fade(DSPStyle.INSET, fade));
		mesh.gradient(x + 4, y + 1, offset, h - 4, 0x008DEBFF, DSPStyle.fade(0x298DEBFF, fade));
		mesh.rect(x + 4, cy, w - 8, 1, DSPStyle.fade(DSPStyle.LINE, fade));
		mesh.rect(x + 4, cy, offset, 1, DSPStyle.fade(DSPStyle.WASH, fade));
		mesh.rect(x + offset + 2, cy - 1, 4, 3, DSPStyle.fade(over ? DSPStyle.BAR : DSPStyle.TEXT, fade));
		if (focus) {
			mesh.frame(x, y, w, h, DSPStyle.fade(DSPStyle.BAR, fade));
		}
		mesh.finish();
		label(g, mc.font, widget.getMessage(), x + 4, y + h * .5F - 1.5F, w - 8, 1F,
			DSPStyle.fade(widget.active ? DSPStyle.TEXT : DSPStyle.MUTED, fade), true);
	}

	/** Same fitted, localizable text path for headings, buttons and the file inspector. */
	public static void label(GuiGraphics g, Font font, Component text, float x, float cy, int width, float size, int color, boolean centered) {
		if (width <= 0 || size <= 0 || (color >>> 24) < 4) {
			return;
		}
		float scale = Math.min(size, Math.max(.85F, width / (float) Math.max(1, font.width(text))));
		int available = Math.max(1, (int) (width / scale));
		FormattedCharSequence run = text.getVisualOrderText();
		if (font.width(run) > available) {
			FormattedText line = font.substrByWidth(text, Math.max(0, available - font.width(CommonComponents.ELLIPSIS)));
			run = Language.getInstance().getVisualOrder(FormattedText.composite(line, CommonComponents.ELLIPSIS));
		}
		float spare = width - font.width(run) * scale;
		g.pose().pushPose();
		try {
			g.pose().translate(x + (centered ? spare / 2 : font.isBidirectional() ? spare : 0), cy - (font.lineHeight - 2) * scale / 2, 0);
			g.pose().scale(scale, scale, 1);
			g.drawString(font, run, 0, 0, color, false);
		} finally {
			g.pose().popPose();
		}
	}
}
