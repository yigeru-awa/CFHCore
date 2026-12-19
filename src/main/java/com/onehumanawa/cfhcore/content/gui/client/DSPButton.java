package com.onehumanawa.cfhcore.content.gui.client;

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

	public static void draw(GuiGraphics g, AbstractWidget button, Skin skin,
			DSPMainMenuButton motion, float fade, boolean icon) {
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
			float bar = motion.bar();
			float wash = motion.wash();
			titleLight(mesh, x, y, w, h, fade, bar, wash, focus, highContrast, g.guiWidth() < g.guiHeight());
			int iconColor = !button.active ? ink : over ? DSPStyle.BAR : DSPStyle.SIGNAL;
			TitleGlyph.draw(mesh, button.getMessage(), x + h * .68F, cy, h, DSPStyle.fade(iconColor, fade));
			inset = Math.round(h * (1.30F + bar * .13F));
			scale = Math.max(.95F, h * .43F / mc.font.lineHeight) * motion.type() / .6F;
			left = true;
		} else if (skin == Skin.TAB || skin == Skin.SELECTED_TAB || skin == Skin.UTILITY) {
			if (skin == Skin.SELECTED_TAB) {
				Projection.selection(mesh, x, y, w, h, DSPStyle.fade(DSPStyle.SIGNAL, fade));
				ink = DSPStyle.SIGNAL;
			} else if (motion.wash() > 0) {
				mesh.glow(x + w * .5F, cy, w * .54F, h * .75F, DSPStyle.fade(DSPStyle.WASH, motion.wash() * fade * .27F));
			}
			if (focus) {
				Projection.focus(mesh, x, y, w, h, fade);
			}
			if (skin == Skin.TAB && !over) {
				ink = DSPStyle.MUTED;
			}
		} else {
			int fill = glass(button.active, down, motion.wash());
			if (skin == Skin.ESCAPE && !highContrast) {
				float cx = x + w * .5F;
				mesh.glow(cx, cy, w * .76F, h * .93F, DSPStyle.fade(0xD006162D, fade));
				mesh.glow(cx, cy, w * .56F, h * .66F, DSPStyle.fade(fill, fade));
				mesh.beam(x, y + h - 1, w, 1F, DSPStyle.fade(DSPStyle.SIGNAL, fade * (.22F + .76F * motion.bar())));
			} else {
				CommandControls.plate(mesh, x, y, w, h, fill, button.active, over, fade);
			}
			if (focus || highContrast && over) {
				Projection.focus(mesh, x, y, w, h, fade);
			}
		}
		mesh.finish();
		if (!icon) {
			int end = skin == Skin.TITLE_BADGE ? Math.max(17, h / 2 + 10) : inset;
			if (skin == Skin.ESCAPE
					&& CommandControls.role(button.getMessage(), false, false) == CommandControls.Role.DEPARTURE) {
				end = 18;
			}
			label(g, mc.font, button.getMessage(), x + inset, cy, w - inset - end, scale, DSPStyle.fade(ink, fade), !left);
		}
	}

	/** Keep the far side of each title action open to the sky. The icon acts as its light source. */
	static void titleLight(OrbitalGeometry g, float x, float y, float w, float h, float fade, float bar,
			float wash, boolean focus, boolean contrast, boolean narrow) {
		float cy = y + h * .5F;
		float cx = x + h * .68F;
		if (contrast || narrow) {
			g.plate(x, y, w, h, h * .38F, DSPStyle.fade(0xFF0A243B, fade * (contrast ? 1 : .85F)),
				DSPStyle.fade(0xFF050E20, fade * (contrast ? 1 : .78F)));
		}
		if (!contrast) {
			g.glow(x + w * .35F, cy, w * .64F, h * .87F, DSPStyle.fade(0xFF09223F, fade * (.48F + wash * .32F)));
			g.glow(cx, cy, h * 1.18F, h * .74F, DSPStyle.fade(DSPStyle.WASH, fade * (.15F + .18F * wash)));
		}
		float start = x + h * .15F;
		float base = y + h - 1;
		g.beam(start, base, w * .76F, .8F, DSPStyle.fade(DSPStyle.SIGNAL, fade * (.24F + bar * .56F)));
		if (wash > .001F) {
			float span = w * (.30F + .66F * bar);
			g.glow(start + span * .5F, cy, span * .52F, h * .56F, DSPStyle.fade(0xFF46CBF3, wash * fade * .32F));
			g.beam(start, base, span, 1, DSPStyle.fade(DSPStyle.SIGNAL, fade * wash));
			g.glow(start + span * .8F, base, h * .48F, h * .16F, DSPStyle.fade(DSPStyle.WASH, fade * wash * .85F));
			g.rounded(cx - h * .43F, cy - h * .43F, h * .86F, h * .86F, h * .43F, .7F,
				DSPStyle.fade(DSPStyle.SIGNAL, fade * wash * .68F), 0, 0);
		}
		if (focus || contrast && bar > .5F) {
			Projection.focus(g, x, y, w, h, fade);
		}
	}

	public static int glass(boolean active, boolean pressed, float hover) {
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
		int ink = DSPStyle.fade(over ? DSPStyle.BAR : DSPStyle.SIGNAL, fade);
		mesh.plate(x, y, w, h, h * .32F, DSPStyle.fade(DSPStyle.WELL, fade), DSPStyle.fade(DSPStyle.INSET, fade));
		mesh.rect(x + 4, cy, w - 8, 1, DSPStyle.fade(DSPStyle.LINE_SOFT, fade));
		mesh.horizontal(x + 4, cy, offset, 1, DSPStyle.fade(DSPStyle.LILAC, fade), ink);
		mesh.glow(x + offset + 4, cy + .5F, 7, 4, DSPStyle.fade(ink, .5F));
		mesh.plate(x + offset + 2, cy - 1.5F, 4, 4, 2, DSPStyle.fade(DSPStyle.TEXT, fade), ink);
		if (focus) {
			Projection.focus(mesh, x, y, w, h, fade);
		}
		mesh.finish();
		label(g, mc.font, widget.getMessage(), x + 4, y + h * .5F - 1.5F, w - 8, 1F,
			DSPStyle.fade(widget.active ? DSPStyle.TEXT : DSPStyle.MUTED, fade), true);
	}

	/** Same fitted, localizable text path for headings, buttons and the file inspector. */
	public static void label(GuiGraphics g, Font font, Component text, float x, float cy, int width,
			float size, int color, boolean centered) {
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
			g.pose().translate(x + (centered ? spare / 2 : font.isBidirectional() ? spare : 0),
				cy - (font.lineHeight - 2) * scale / 2, 0);
			g.pose().scale(scale, scale, 1);
			g.drawString(font, run, 0, 0, color, false);
		} finally {
			g.pose().popPose();
		}
	}
}
