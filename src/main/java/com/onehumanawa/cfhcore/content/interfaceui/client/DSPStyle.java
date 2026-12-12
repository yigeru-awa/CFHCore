package com.onehumanawa.cfhcore.content.interfaceui.client;

/** Dark glass, cool instrument markings and a warm focus color sampled from the accretion disk. */
public final class DSPStyle {
	public static final int WINDOW_BASE = 0xFF050B16;
	public static final int WINDOW_LIGHT = 0xFF142E46;
	public static final int WELL = 0x9B020B17;
	public static final int CONTROL = 0x71386B8B;
	public static final int CONTROL_OVER = 0xCD386B8B;
	public static final int CONTROL_DOWN = 0x96386B8B;
	public static final int TAB_RULE = 0x6575B7D6;
	public static final int BAR = 0xFFFFBA70;
	public static final int WASH = 0xFF8DEBFF;
	public static final int TEXT = 0xFFF0F9FF;
	public static final int MUTED = 0xE2B2CCDD;

	// Semantic variants for inventory and HUD artwork, independent of the full-screen window material.
	public static final int VOID = 0xC0060D19;
	public static final int PANEL = 0xEB0E2134;
	public static final int INSET = 0xDB061423;
	public static final int LINE = 0xA36BB6DA;
	public static final int LINE_SOFT = 0x506BB6DA;
	public static final int SIGNAL = WASH;
	public static final int SIGNAL_SOFT = 0x998DEBFF;
	public static final int AMBER = BAR;
	public static final int ERROR = 0xFFF6A19A;

	private DSPStyle() {
	}

	public static int fade(int color, float factor) {
		return color & 0xFFFFFF | Math.round((color >>> 24) * Math.clamp(factor, 0F, 1F)) << 24;
	}
}
