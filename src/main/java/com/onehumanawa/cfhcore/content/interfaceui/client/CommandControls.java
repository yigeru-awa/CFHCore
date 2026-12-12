package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;

/** Shared backing for native controls. The owning widget draws its own label, icon, tooltip and focus target. */
public final class CommandControls {
	private static final String CREATE_MENU = "com.simibubi.create.infrastructure.gui.OpenCreateMenuButton";

	enum Role { NORMAL, LEAD, BACK, EXIT, DEPARTURE, BADGE, CYCLE, ICON }
	enum State { IDLE, HOVER, FOCUS, ENGAGED, DISABLED }

	private CommandControls() {
	}

	static Role role(Component label, boolean cycle, boolean icon) {
		if (icon) return Role.ICON;
		if (cycle) return Role.CYCLE;
		if (!(label.getContents() instanceof TranslatableContents translated)) return Role.NORMAL;
		return switch (translated.getKey()) {
			case "menu.singleplayer", "menu.playdemo", "menu.returnToGame", "selectWorld.create", "selectWorld.select", "selectServer.select" -> Role.LEAD;
			case "menu.disconnect", "menu.returnToMenu" -> Role.DEPARTURE;
			case "gui.back", "gui.cancel" -> Role.BACK;
			case "fml.menu.mods" -> Role.BADGE;
			case "menu.quit", "selectWorld.delete", "selectServer.delete" -> Role.EXIT;
			default -> Role.NORMAL;
		};
	}

	static State state(boolean active, boolean hovered, boolean focused, boolean down) {
		if (!active) return State.DISABLED;
		if (down && hovered && focused) return State.ENGAGED;
		return focused ? State.FOCUS : hovered ? State.HOVER : State.IDLE;
	}

	static int rightInset(Role role, int w) {
		return role == Role.BADGE || role == Role.DEPARTURE ? Math.min(w, 21) : 4;
	}

	public static boolean stockFace(ResourceLocation id) {
		return id.getNamespace().equals("minecraft") && switch (id.getPath()) {
			case "widget/button", "widget/button_disabled", "widget/button_highlighted" -> true;
			default -> false;
		};
	}

	public static void nativeFace(GuiGraphics graphics, AbstractWidget widget, int x, int y, int w, int h) {
		Minecraft mc = Minecraft.getInstance();
		boolean keyFocus = widget.isFocused() && mc.getLastInputType().isKeyboard();
		boolean held = mc.screen != null && mc.screen.isDragging() && mc.screen.getFocused() == widget && widget.isHovered();
		State current = state(widget.active, widget.isHovered(), keyFocus || held, held);
		boolean bareIcon = widget.getClass().getName().equals(CREATE_MENU);
		paint(graphics, x, y, 0, w, h, current, bareIcon, widget.active && keyFocus, 1);
	}

	static int backing(boolean bareIcon, State state) {
		if (bareIcon) {
			return switch (state) {
				case IDLE, DISABLED -> 0;
				case HOVER, FOCUS -> 0x18BDFFFF;
				case ENGAGED -> 0x2DBDFFFF;
			};
		}
		return DSPButton.glass(state != State.DISABLED, state == State.ENGAGED, state == State.IDLE ? 0 : 1);
	}

	/** Fallback for named atlas chrome rendered separately from its glyph (stock sprite buttons, JEI, Create, etc.). */
	public static void surface(GuiGraphics graphics, int x, int y, int z, int w, int h, boolean active, boolean over, float fade) {
		paint(graphics, x, y, z, w, h, state(active, over, false, false), false, false, fade);
	}

	private static void paint(GuiGraphics graphics, int x, int y, int z, int w, int h, State state,
			boolean bareIcon, boolean keyFocus, float fade) {
		int fill = backing(bareIcon, state);
		if (w < 1 || h < 1 || ((fill >>> 24) == 0 && !keyFocus)) return;
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		if (bareIcon) {
			g.rect(x, y, w, h, DSPStyle.fade(fill, fade));
		} else {
			plate(g, x, y, w, h, fill, state != State.DISABLED, state != State.IDLE && state != State.DISABLED, fade);
		}
		if (keyFocus) {
			g.frame(x, y, w, h, DSPStyle.fade(DSPStyle.BAR, fade));
		}
		g.finish();
	}

	/** One chamfered face for native, pause and settings controls, including small icon-only buttons. */
	static void plate(OrbitalGeometry g, int x, int y, int w, int h, int fill, boolean active, boolean over, float fade) {
		float cut = Math.min(6F, Math.min(w, h) * .19F);
		int rim = !active ? DSPStyle.LINE_SOFT : over ? DSPStyle.SIGNAL : DSPStyle.LINE;
		int base = active ? 0xD309182A : DSPStyle.WELL;
		g.instrument(x, y, w, h, cut, .7F, DSPStyle.fade(rim, fade),
			DSPStyle.fade(fill, fade), DSPStyle.fade(base, fade));
		if (active && over && w > 24) {
			g.rect(x, y + h - 1, Math.min(20, w * .25F), 1F, DSPStyle.fade(DSPStyle.BAR, fade));
		}
	}

	/** Replace only the two general-purpose stock utility glyphs, never item or mod artwork. */
	public static boolean utilityIcon(GuiGraphics graphics, ResourceLocation icon, int x, int y, int w, int h, float fade) {
		boolean globe = icon.getNamespace().equals("minecraft") && icon.getPath().equals("icon/language");
		boolean person = icon.getNamespace().equals("minecraft") && icon.getPath().equals("icon/accessibility");
		if (!globe && !person) return false;
		int color = DSPStyle.fade(DSPStyle.SIGNAL, fade);
		OrbitalGeometry g = OrbitalGeometry.widget(graphics, 0);
		float cx = x + w / 2F;
		float cy = y + h / 2F;
		float r = Math.min(w, h) * .42F;
		polygon(g, cx, cy, r, r, 12, color);
		if (globe) {
			polygon(g, cx, cy, r * .45F, r, 12, color);
			g.line(cx - r, cy, cx + r, cy, .9F, color);
		} else {
			g.rect(cx - .75F, cy - r * .64F, 1.5F, 1.5F, color);
			g.line(cx - r * .59F, cy - .65F, cx + r * .59F, cy - .65F, 1, color);
			g.line(cx, cy - .65F, cx, cy + r * .21F, 1, color);
			g.line(cx - r * .37F, cy + r * .60F, cx, cy + r * .21F, 1, color);
			g.line(cx + r * .37F, cy + r * .60F, cx, cy + r * .21F, 1, color);
		}
		g.finish();
		return true;
	}

	private static void polygon(OrbitalGeometry g, float cx, float cy, float rx, float ry, int sides, int color) {
		for (int i = 0; i < sides; i++) {
			double from = i * (Math.PI * 2 / sides);
			double to = (i + 1) * (Math.PI * 2 / sides);
			g.line(cx + rx * (float) Math.cos(from), cy + ry * (float) Math.sin(from),
				cx + rx * (float) Math.cos(to), cy + ry * (float) Math.sin(to), .9F, color);
		}
	}

	static void chevron(OrbitalGeometry g, float cx, float cy, float w, float h, boolean right, int color) {
		float dx = (right ? w : -w) / 2;
		g.line(cx - dx, cy - h / 2, cx + dx, cy, 1, color);
		g.line(cx + dx, cy, cx - dx, cy + h / 2, 1, color);
	}
}
