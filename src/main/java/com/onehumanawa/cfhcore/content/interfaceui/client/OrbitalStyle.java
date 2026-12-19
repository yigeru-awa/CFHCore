package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.gui.GuiGraphics;

/** Shared palette and floating surface for editor windows and modal sheets. */
public final class OrbitalStyle {
	public static final int VOID = DSPStyle.VOID;
	public static final int PANEL = DSPStyle.PANEL;
	public static final int INSET = DSPStyle.INSET;
	public static final int LINE = DSPStyle.LINE;
	public static final int TEXT = DSPStyle.TEXT;
	public static final int MUTED = DSPStyle.MUTED;
	public static final int SIGNAL = DSPStyle.SIGNAL;
	public static final int SIGNAL_SOFT = DSPStyle.SIGNAL_SOFT;
	public static final int AMBER = DSPStyle.AMBER;
	public static final int ERROR = DSPStyle.ERROR;

	private OrbitalStyle() {
	}

	public static void panel(GuiGraphics graphics, int x, int y, int w, int h) {
		OrbitalGeometry geometry = OrbitalGeometry.widget(graphics, 0);
		Projection.panel(geometry, x, y, w, h);
		geometry.finish();
	}
}
