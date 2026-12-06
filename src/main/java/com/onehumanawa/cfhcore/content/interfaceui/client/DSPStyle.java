package com.onehumanawa.cfhcore.content.interfaceui.client;

/** Menu materials sampled from the installed main, escape, options and load scene objects. */
public final class DSPStyle {
	public static final int WINDOW_BASE = 0xFF1E2730;
	public static final int WINDOW_LIGHT = 0xF34F6C7A;
	public static final int WELL = 0x4B000000;
	public static final int CONTROL = 0x777DA6BE;
	public static final int CONTROL_OVER = 0xB97DA6BE;
	public static final int CONTROL_DOWN = 0x8B7DA6BE;
	public static final int TAB_RULE = 0x8CFFFFFF;
	public static final int BAR = 0xFFF3A600;
	public static final int WASH = 0xFFBDFFFF;
	public static final int TEXT = 0xFFFFFFFF;
	public static final int MUTED = 0xB7D2DFE6;

	// Semantic variants for inventory and HUD artwork, independent of the full-screen window material.
	public static final int VOID = 0xA3132028;
	public static final int PANEL = 0xDE1E2730;
	public static final int INSET = 0xCB142029;
	public static final int LINE = 0xA77DA6BE;
	public static final int LINE_SOFT = 0x687DA6BE;
	public static final int SIGNAL = 0xFFBDFFFF;
	public static final int SIGNAL_SOFT = 0x82BDFFFF;
	public static final int AMBER = BAR;
	public static final int ERROR = 0xFFF6A19A;

	private DSPStyle() {
	}

	public static int fade(int color, float factor) {
		return color & 0xFFFFFF | Math.round((color >>> 24) * Math.clamp(factor, 0F, 1F)) << 24;
	}
}
