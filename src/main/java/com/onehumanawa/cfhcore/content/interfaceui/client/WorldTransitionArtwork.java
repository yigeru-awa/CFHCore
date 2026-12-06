package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** Shader-backed planetary horizon and native status rail, with a static pre-shader fallback. */
public final class WorldTransitionArtwork {
	public static final int INK = DSPStyle.TEXT;
	private static final int SKY = 0xFF0E1721;
	private static final int TRACK = 0x91688698;
	private static final int LIMB = 0xBDACDDE8;
	private static final int MAX_CHUNK_DIAMETER = 13;
	private static final Component GENERATION = Component.translatable("cfhcore.interface.transition.world_generation");

	private WorldTransitionArtwork() {
	}

	/** Anchored to the safe lower third. Only chunk generation needs the small telemetry area on the right. */
	public record Frame(int x, int y, int width, int height, boolean wide) {
		public static Frame fit(int width, int height) {
			if (width < 144 || height < 108) {
				return null;
			}
			int margin = Mth.clamp(width / 14, 12, 68);
			boolean wide = width >= 364 && height >= 144;
			int extent = Math.min(width - 2 * margin, wide ? Math.min(432, width * 3 / 5) : 260);
			int block = wide ? 55 : 47;
			int bottom = Mth.clamp(height / 8, 12, 60);
			return new Frame(margin, height - bottom - block, extent, block, wide);
		}

		public int labelX() {
			return x;
		}

		public int labelY() {
			return y + 5;
		}

		public int labelWidth() {
			return width - (wide ? 48 : 0);
		}

		public int labelHeight() {
			return height - 19;
		}

		int barY() {
			return y + height - 4;
		}
	}

	public static void backdrop(GuiGraphics graphics, int width, int height) {
		if (width < 1 || height < 1 || OrbitalScene.transition(graphics, width, height, 1F)) {
			return;
		}
		OrbitalGeometry g = OrbitalGeometry.widget(graphics, 0);
		g.gradient(0, 0, width, height, SKY, 0xFF385166);
		float thickness = height * .065F;
		for (int i = 0; i < 90; i++) {
			float tx = noise(i * 2 + 1);
			float ty = noise(i * 2 + 2) * .68F;
			if (ty < horizon(tx) - .012F) {
				float size = Math.max(.4F, Math.min(1.2F, height / 600F)) * (i % 9 == 0 ? 1.3F : .75F);
				g.rect(tx * width, ty * height, size, size, i % 9 == 0 ? 0xBCDEEFF2 : 0x6592B4C1);
			}
		}
		// A static limb avoids render-target reads and shader/resource lookups during a reload or spawn preparation.
		int steps = Mth.clamp(width / 9, 32, 144);
		float x0 = 0;
		float y0 = height * horizon(0);
		for (int i = 1; i <= steps; i++) {
			float t = i / (float) steps;
			float x1 = t * width;
			float y1 = height * horizon(t);
			g.ribbon(x0, x1, y0 - thickness, y1 - thickness, y0, y1, 0x005897B1, 0x915897B1);
			g.ribbon(x0, x1, y0, y1, height, height, 0xFF223946, 0xFF111B25);
			g.ribbon(x0, x1, y0, y1, y0 + thickness * .75F, y1 + thickness * .75F, 0x9E5E99AC, 0x005E99AC);
			g.ribbon(x0, x1, y0 - .4F, y1 - .4F, y0 + .55F, y1 + .55F, LIMB, 0x72BCE6EB);
			x0 = x1;
			y0 = y1;
		}
		g.finish();
	}

	private static float horizon(float t) {
		float distance = t - .77F;
		return .35F + distance * distance * .61F;
	}

	private static float noise(int seed) {
		int hash = seed * 0x9E3779B9;
		hash ^= hash >>> 16;
		hash *= 0x7FEB352D;
		return (hash >>> 8) / 16777216F;
	}

	public static void preparing(GuiGraphics graphics, Frame frame, long elapsedMillis, double motion) {
		OrbitalGeometry g = OrbitalGeometry.widget(graphics, 0);
		int width = frame.labelWidth();
		float span = Math.min(32, width * .18F);
		float t = (float) ((Math.max(0L, elapsedMillis) * Mth.clamp(motion, 0, 1) % 2400.0) / 2400.0);
		float sweep = motion <= 0 ? .5F : .5F - .5F * Mth.cos(t * Mth.TWO_PI);
		g.rect(frame.x(), frame.barY(), width, 1, TRACK);
		g.rect(frame.x() + (width - span) * sweep, frame.barY() - .4F, span, 1.8F, DSPStyle.BAR);
		g.finish();
	}

	/** The grid and the determinate line both use the native overworld preparation listener. */
	public static void loading(GuiGraphics graphics, Frame frame, StoringChunkProgressListener listener) {
		OrbitalGeometry g = OrbitalGeometry.widget(graphics, 0);
		if (frame.wide()) {
			chunks(g, listener, frame.x() + frame.width() - 34, frame.y() + 5);
		}
		bar(g, frame.labelX(), frame.barY(), frame.labelWidth(), listener.getProgress() / 100F, 1);
		g.finish();
	}

	public static void progress(GuiGraphics graphics, Font font, int width, int height, Component title, Component stage,
			int progress, long elapsedMillis, double motion) {
		Frame frame = Frame.fit(width, height);
		if (frame == null) {
			if (title != null) {
				graphics.drawCenteredString(font, title, width / 2, Math.max(3, height / 2 - 12), INK);
			}
			if (stage != null) {
				graphics.drawCenteredString(font, stage, width / 2, Math.max(14, height / 2 + 4), DSPStyle.MUTED);
			}
			return;
		}
		if (progress < 0) {
			preparing(graphics, frame, elapsedMillis, motion);
		} else {
			OrbitalGeometry g = OrbitalGeometry.widget(graphics, 0);
			bar(g, frame.labelX(), frame.barY(), frame.labelWidth(), progress / 100F, 1);
			g.finish();
		}
		if (title != null) {
			label(graphics, font, frame, title, frame.labelY() + (stage == null ? 6 : 0), 1.25F, INK);
		}
		if (stage != null) {
			label(graphics, font, frame, stage, frame.labelY() + 17, 1F, DSPStyle.MUTED);
		}
	}

	public static void loadingText(GuiGraphics graphics, Font font, Frame frame, Component nativeProgress) {
		label(graphics, font, frame, GENERATION, frame.labelY(), 1F, DSPStyle.MUTED);
		label(graphics, font, frame, nativeProgress, frame.labelY() + 14, 1.55F, INK);
	}

	private static void label(GuiGraphics graphics, Font font, Frame frame, Component text, int y, float maxScale, int color) {
		float scale = Math.min(maxScale, frame.labelWidth() / (float) Math.max(1, font.width(text)));
		graphics.pose().pushPose();
		try {
			graphics.pose().translate(frame.labelX(), y, 0);
			graphics.pose().scale(scale, scale, 1);
			graphics.drawString(font, text, 0, 0, color, false);
		} finally {
			graphics.pose().popPose();
		}
	}

	/** Font- and texture-free mark for the early resource reload; its fade belongs to the native overlay. */
	public static void reloadMark(GuiGraphics graphics, float opacity) {
		if (opacity <= 0) {
			return;
		}
		float cx = graphics.guiWidth() * .5F;
		float cy = graphics.guiHeight() * .46F;
		float radius = Mth.clamp(graphics.guiHeight() * .055F, 9, 28);
		OrbitalGeometry g = OrbitalGeometry.widget(graphics, 0);
		float previousX = cx - radius;
		float previousY = cy + radius * .12F;
		for (int i = 1; i <= 32; i++) {
			float t = i / 32F;
			float x = cx + (2 * t - 1) * radius;
			float y = cy + (.12F - 1.35F * t * (1 - t)) * radius;
			g.line(previousX, previousY, x, y, 1.2F, DSPStyle.fade(DSPStyle.WASH, opacity));
			previousX = x;
			previousY = y;
		}
		g.rect(cx - 2, cy - radius * .45F, 4, 1, DSPStyle.fade(DSPStyle.BAR, opacity));
		g.finish();
	}

	public static void bar(OrbitalGeometry g, int x, int y, int width, float progress, float opacity) {
		if (width <= 0 || opacity <= 0) {
			return;
		}
		g.rect(x, y, width, 1.5F, DSPStyle.fade(TRACK, opacity));
		g.rect(x, y - .25F, width * Mth.clamp(progress, 0F, 1F), 2F, DSPStyle.fade(DSPStyle.WASH, opacity));
	}

	private static void chunks(OrbitalGeometry g, StoringChunkProgressListener listener, int left, int top) {
		int diameter = listener.getDiameter();
		int shown = Math.min(diameter, MAX_CHUNK_DIAMETER);
		if (shown <= 0) {
			return;
		}
		int offset = (diameter - shown) / 2;
		float step = 32F / shown;
		g.rect(left - 2, top - 2, 36, 36, DSPStyle.WELL);
		for (int z = 0; z < shown; z++) {
			for (int x = 0; x < shown; x++) {
				ChunkStatus status = listener.getStatus(x + offset, z + offset);
				float t = status == null ? 0 : status.getIndex() / (float) Math.max(1, ChunkStatus.FULL.getIndex());
				int color = status == null ? DSPStyle.LINE_SOFT : DSPStyle.fade(DSPStyle.WASH, .23F + .77F * t);
				g.rect(left + x * step, top + z * step, step * .8F, step * .8F, color);
			}
		}
	}
}
