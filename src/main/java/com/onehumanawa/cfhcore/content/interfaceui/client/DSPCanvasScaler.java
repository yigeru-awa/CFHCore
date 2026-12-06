package com.onehumanawa.cfhcore.content.interfaceui.client;

/** Converts the reference canvas into Minecraft GUI pixels, not framebuffer pixels. */
public record DSPCanvasScaler(int width, int height, float unit) {
	public static DSPCanvasScaler of(int width, int height, int displayHeight) {
		int reference = displayHeight < 64 ? 1080 : displayHeight;
		while (reference <= 540) {
			reference *= 2;
		}
		reference = switch (reference) {
			case 720 -> 900;
			case 768 -> 960;
			case 800 -> 1000;
			default -> Math.max(900, reference);
		};
		while (reference >= 1800) {
			reference /= 2;
		}
		if (reference > 1440) {
			reference = Math.round(reference * .75F);
		}
		return new DSPCanvasScaler(width, height, height / (float) reference);
	}

	public int px(float referencePixels) {
		return Math.round(referencePixels * unit);
	}

	/** The minimum sizes are for readable labels at large Minecraft GUI scales. */
	public record Box(int x, int y, int width, int height) {
		public int right() {
			return x + width;
		}

		public int bottom() {
			return y + height;
		}
	}
}
