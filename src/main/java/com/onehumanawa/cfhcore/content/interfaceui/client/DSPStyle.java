package com.onehumanawa.cfhcore.content.interfaceui.client;

/** Translucent indigo layers, cyan light and warm signals reserved for focus and activity. */
public final class DSPStyle {
	public static final int WINDOW_BASE = 0xFF060C20;
	public static final int WINDOW_LIGHT = 0xFF0C223B;
	public static final int WELL = 0x6B030D21;
	public static final int CONTROL = 0x544987B5;
	public static final int CONTROL_OVER = 0xA74987B5;
	public static final int CONTROL_DOWN = 0x804987B5;
	public static final int TAB_RULE = 0x385FCEDC;
	public static final int BAR = 0xFFFFCD87;
	public static final int WASH = 0xFF85F6FF;
	public static final int TEXT = 0xFFF0FDFF;
	public static final int MUTED = 0xFFB3CFE0;

	// Semantic variants for inventory and HUD artwork, independent of the full-screen window material.
	public static final int VOID = 0xAF040B1D;
	public static final int PANEL = 0xC10B2A42;
	public static final int INSET = 0xB2091231;
	public static final int LINE = 0x9972DCE9;
	public static final int LINE_SOFT = 0x446CD9F4;
	public static final int SIGNAL = WASH;
	public static final int SIGNAL_SOFT = 0x9583F5FF;
	public static final int LILAC = 0xFFB6AEFF;
	public static final int MINT = 0xFF77F9CD;
	public static final int AMBER = BAR;
	public static final int ERROR = 0xFFF6A19A;

	private DSPStyle() {
	}

	public static int fade(int color, float factor) {
		return color & 0xFFFFFF | Math.round((color >>> 24) * Math.clamp(factor, 0F, 1F)) << 24;
	}
}
