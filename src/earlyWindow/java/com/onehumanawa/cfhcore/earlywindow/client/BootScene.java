package com.onehumanawa.cfhcore.earlywindow.client;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.Random;

/** Artwork in FML's 854 by 480 design space. Cache the star field and planet for the length of a boot. */
final class BootScene {
	private static final int WIDTH = 854;
	private static final int HEIGHT = 480;
	private static final int CENTER = WIDTH / 2;
	private static final Color INK = new Color(0xECFAFF);
	private static final Color CYAN = new Color(0x60E6FF);
	private static final Color GOLD = new Color(0xFFBF78);
	private static final Color MUTED = new Color(0x93B4CE);
	private static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 12);
	private static final Font TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 38);
	private static final Font PERCENT = MONO.deriveFont(Font.BOLD, 17F);
	private static final Color MINOR_TICK = new Color(82, 182, 222, 128);
	private static final Color SCALE = new Color(68, 112, 141);
	private static final Color EMPTY_BAR = new Color(0x25475D);
	private static final BasicStroke THIN = new BasicStroke(1F);
	private static final Line2D[] DIAL = dial();

	private final BootText text;
	private final String title;
	private final String prefix;
	private final String suffix;
	private final String systemVersion;
	private final String baseVersion;
	private BufferedImage sky;
	private int lastSecond = -1;
	private String timer;

	BootScene(String minecraft, BootText text) {
		this.text = text;
		this.title = text.get("brand");
		this.prefix = title.substring(0, title.length() - 2);
		this.suffix = title.substring(title.length() - 2);
		this.systemVersion = text.get("version");
		this.baseVersion = text.get("base", minecraft == null || minecraft.isBlank() ? "1.21.1" : minecraft);
	}

	void draw(BufferedImage frame, double seconds, double elapsed, BootProgress progress, long used, long limit) {
		if (sky == null || sky.getWidth() != frame.getWidth() || sky.getHeight() != frame.getHeight()) {
			sky = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
			Graphics2D background = graphics(sky);
			try {
				landscape(background);
			} finally {
				background.dispose();
			}
		}
		Graphics2D g = graphics(frame);
		try {
			g.setColor(Color.BLACK);
			g.fillRect(0, 0, WIDTH, HEIGHT);
			opacity(g, .12 + .88 * ease(seconds / 1.25));
			g.drawImage(sky, 0, 0, WIDTH, HEIGHT, null);
			opacity(g, 1);
			lights(g, seconds);
			emblem(g, seconds);
			wordmark(g, seconds);
			status(g, progress, seconds);
			telemetry(g, seconds, elapsed, used, limit);
		} finally {
			g.dispose();
		}
	}

	private static Graphics2D graphics(BufferedImage image) {
		Graphics2D g = image.createGraphics();
		g.scale(image.getWidth() / (double) WIDTH, image.getHeight() / (double) HEIGHT);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		return g;
	}

	private static void landscape(Graphics2D g) {
		g.setPaint(new GradientPaint(0, 0, new Color(0x030711), 0, 335, new Color(0x0C1B36)));
		g.fillRect(0, 0, WIDTH, HEIGHT);
		glow(g, CENTER, 165, 355, 245, new Color(0x103E69), 145);
		glow(g, 92, 303, 420, 210, new Color(0x254293), 108);
		glow(g, 768, 333, 370, 229, new Color(0x5947B3), 97);

		Random random = new Random(854480);
		for (int i = 0; i < 560; i++) {
			double x = random.nextDouble() * WIDTH;
			double y = random.nextDouble() * 362;
			double size = .45 + random.nextDouble() * 1.13;
			g.setColor(new Color(168, 217, 255, random.nextInt(125) + 30));
			g.fill(new Ellipse2D.Double(x, y, size, size));
		}

		// The line of dawn follows the planet limb. Stack transparent strokes to soften the atmosphere.
		Ellipse2D limb = new Ellipse2D.Double(CENTER - 1440, 303, 2880, 2880);
		for (int i = 80; i > 0; i--) {
			g.setStroke(new BasicStroke(i * i * .03F));
			g.setColor(new Color(26, 133, 255, 4));
			g.draw(limb);
		}
		g.setPaint(new GradientPaint(0, 303, new Color(0x123361), 0, 368, new Color(0x050C19)));
		g.fill(limb);
		g.setClip(limb);
		for (int i = -16; i <= 16; i++) {
			line(g, CENTER + i * 26, 303, CENTER + i * 54, HEIGHT, new Color(47, 96, 141, 48), .7F);
		}
		for (int offset : new int[]{4, 11, 22, 38, 62, 95, 139}) {
			g.setStroke(new BasicStroke(.8F));
			g.setColor(new Color(75, 150, 197, 40));
			g.draw(new Ellipse2D.Double(CENTER - 1440, 303 + offset, 2880, 2880));
		}
		g.setClip(null);
		glow(g, CENTER, 373, 355, 103, new Color(0x040A17), 255);
		g.setPaint(new LinearGradientPaint(0, 0, WIDTH, 0, new float[]{0, .25F, .5F, .78F, 1},
				new Color[]{new Color(0x4C64AC), CYAN, INK, new Color(0x67BCFD), new Color(0x827FCE)}));
		g.setStroke(new BasicStroke(1.3F));
		g.draw(limb);
		glow(g, CENTER, 303, 260, 26, new Color(0x37C8FF), 162);
		glow(g, CENTER, 303, 144, 7, INK, 207);
	}

	private static void lights(Graphics2D g, double t) {
		double rise = ease(t / 2.2);
		glow(g, CENTER, 303, 85 + 150 * rise, 9 + 12 * rise, CYAN, (int) (95 + 30 * Math.sin(1.4 * t)));
		line(g, CENTER - 390 * rise, 303, CENTER + 390 * rise, 303, new Color(119, 204, 255, 61), .8F);
		if (rise < 1) {
			double distance = 427 * rise;
			double y = 303 + 1440 - Math.sqrt(1440 * 1440 - distance * distance);
			for (int direction = -1; direction <= 1; direction += 2) {
				double x = CENTER + direction * distance;
				glow(g, x, y, 32, 6, INK, (int) (240 * (1 - rise)));
				glow(g, x, y, 20, 20, CYAN, (int) (200 * (1 - rise)));
			}
		}
		for (int i = 0; i < 17; i++) {
			int x = (i * 229 + 63) % WIDTH;
			int y = (i * 157 + 87) % 256 + 21;
			int intensity = (int) (75 + 70 * Math.cos(t * 1.6 + i));
			if (Math.abs(x - CENTER) > 106) {
				glow(g, x, y, 4, 4, CYAN, intensity);
				line(g, x - 1, y, x + 1, y, INK, .9F);
			}
		}
	}

	/** Only the count of visible tick marks changes during the reveal. */
	private static Line2D[] dial() {
		var marks = new Line2D[72];
		for (int i = 0; i < marks.length; i++) {
			double angle = Math.toRadians(i * 5 - 90);
			double x = Math.cos(angle);
			double y = Math.sin(angle);
			double radius = i % 9 == 0 ? 80 : 76;
			marks[i] = new Line2D.Double(73 * x, 73 * y, radius * x, radius * y);
		}
		return marks;
	}

	private static void emblem(Graphics2D screen, double t) {
		Graphics2D g = (Graphics2D) screen.create();
		g.translate(CENTER, 146);
		double reveal = ease((t - .08) / 1.15);
		double pulse = .5 + .5 * Math.cos(t * 1.65);
		opacity(g, reveal);
		double scale = .65 + .35 * reveal;
		g.scale(scale, scale);
		glow(g, 0, 0, 125, 125, new Color(0x1479AB), (int) (95 + 34 * pulse));
		g.setColor(new Color(54, 161, 210, 95));
		g.setStroke(new BasicStroke(.85F));
		g.draw(new Ellipse2D.Double(-69, -69, 138, 138));
		g.setStroke(THIN);
		for (int i = 0; i < DIAL.length * reveal; i++) {
			g.setColor(i % 9 == 0 ? CYAN : MINOR_TICK);
			g.draw(DIAL[i]);
		}
		for (int i = 0; i < 3; i++) {
			double angle = 36 * t + i * 120;
			g.setColor(i == 0 ? INK : CYAN);
			g.setStroke(new BasicStroke(1.7F));
			g.draw(new Arc2D.Double(-62, -62, 124, 124, angle, 37 * reveal, Arc2D.OPEN));
		}

		// Two opposing fins lock into an H across the luminous equator.
		double shift = 31 * (1 - ease(t / .96));
		for (int i = 0; i < 2; i++) {
			Path2D fin = new Path2D.Double();
			fin.moveTo(-38 - shift, 38);
			fin.lineTo(-22 - shift, -29);
			fin.lineTo(-5 - shift, -37);
			fin.lineTo(-13 - shift, -4);
			fin.lineTo(6 - shift, -4);
			fin.lineTo(-6 - shift, 4);
			fin.lineTo(-15 - shift, 4);
			fin.lineTo(-20 - shift, 25);
			fin.closePath();
			g.setPaint(new GradientPaint(0, -30, INK, 0, 38, CYAN));
			g.fill(fin);
			g.rotate(Math.PI);
		}
		g.rotate(-.28);
		g.setColor(new Color(141, 232, 255, 114));
		g.setStroke(new BasicStroke(.9F));
		g.draw(new Ellipse2D.Double(-99, -24, 198, 48));
		double orbit = t * .91 - 1.4;
		double x = Math.cos(orbit) * 99;
		double y = Math.sin(orbit) * 24;
		g.setColor(GOLD);
		g.setStroke(new BasicStroke(1.65F));
		g.draw(new Arc2D.Double(-99, -24, 198, 48, -Math.toDegrees(orbit), 22, Arc2D.OPEN));
		glow(g, x, y, 16, 16, GOLD, 192);
		glow(g, x, y, 21, 2, GOLD, 185);
		g.setColor(INK);
		g.fill(new Ellipse2D.Double(x - 2.8, y - 2.8, 5.6, 5.6));
		g.dispose();
	}

	private void wordmark(Graphics2D g, double t) {
		double appear = ease((t - .52) / .88);
		opacity(g, appear);
		g.setFont(TITLE);
		int left = CENTER - g.getFontMetrics().stringWidth(title) / 2;
		int y = 267 + (int) ((1 - appear) * 10);
		g.setColor(INK);
		g.drawString(prefix, left, y);
		g.setColor(CYAN);
		g.drawString(suffix, left + g.getFontMetrics().stringWidth(prefix), y);
		opacity(g, 1);
	}

	private void status(Graphics2D g, BootProgress progress, double t) {
		int left = CENTER - 200;
		int right = CENTER + 200;
		int y = 380;
		String caption = progress.caption(text);
		g.setFont(text.caption(caption, false));
		g.setColor(INK);
		boolean counted = progress.steps() > 0 && !progress.task().equals("Minecraft Progress");
		g.setClip(left, y - 39, counted ? 217 : 313, 30);
		g.drawString(caption, left, y - 15);
		g.setClip(null);
		g.setColor(new Color(0x234057));
		g.fillRect(left, y, 400, 4);
		if (progress.steps() > 0) {
			double value = progress.current() / (double) progress.steps();
			int width = (int) Math.round(value * 400);
			g.setPaint(new GradientPaint(left, 0, new Color(0x5175FF), left + 400, 0, CYAN));
			g.fillRect(left, y, width, 4);
			if (width > 0) {
				glow(g, left + width, y + 2, 15, 9, CYAN, 158);
				g.setColor(INK);
				g.fillRect(left + width - 1, y - 1, 2, 6);
			}
			if (counted) {
				g.setFont(MONO);
				right(g, progress.current() + " / " + progress.steps(), right - 60, y - 15, MUTED);
			}
			g.setFont(PERCENT);
			right(g, 100L * progress.current() / progress.steps() + "%", right, y - 15, CYAN);
		} else {
			double pos = CENTER - 195 * Math.cos(t * 2.5);
			g.setClip(left, y, 400, 4);
			glow(g, pos, y + 2, 102, 9, CYAN, 255);
			g.setClip(null);
			for (int i = 0; i < 3; i++) {
				g.setColor(new Color(104, 230, 255, (int) (151 + 98 * Math.sin(5 * t - i))));
				g.fillRect(right - 22 + i * 9, y - 21, 4, 4);
			}
		}
		for (int i = 0; i <= 20; i++) {
			int x = left + i * 20;
			line(g, x, y + 8, x, y + (i % 5 == 0 ? 13 : 10), SCALE, 1);
		}
	}

	private void telemetry(Graphics2D g, double t, double elapsed, long used, long limit) {
		opacity(g, ease(t / .64));
		g.setFont(MONO);
		g.setColor(MUTED);
		g.drawString(systemVersion, 50, 35);
		g.drawString(baseVersion, 28, 455);
		for (int i = 0; i < 3; i++) {
			line(g, 28 + i * 5, 35, 32 + i * 5, 26, i == 2 ? GOLD : CYAN, 2);
		}
		if ((int) elapsed != lastSecond) {
			lastSecond = (int) elapsed;
			timer = text.get("timer", String.format(Locale.ROOT, "%02d:%02d", lastSecond / 60, lastSecond % 60));
		}
		right(g, timer, 826, 35, INK);
		g.setColor(CYAN);
		g.fillOval(764, 28, 5, 5);
		glow(g, 766, 30, 8, 8, CYAN, (int) (129 + 99 * Math.sin(t * 4)));
		String heap = text.get("memory", used, limit);
		g.setFont(text.caption(heap, true));
		right(g, heap, 756, 455, MUTED);
		for (int i = 0; i < 12; i++) {
			g.setColor(i * limit < used * 12 ? CYAN : EMPTY_BAR);
			g.fillRect(768 + i * 5, 447, 3, 8);
		}
		opacity(g, 1);
	}

	private static void right(Graphics2D g, String value, int x, int y, Color color) {
		g.setColor(color);
		g.drawString(value, x - g.getFontMetrics().stringWidth(value), y);
	}

	private static void line(Graphics2D g, double x, double y, double u, double v, Color color, float stroke) {
		g.setStroke(stroke == 1F ? THIN : new BasicStroke(stroke));
		g.setColor(color);
		g.draw(new Line2D.Double(x, y, u, v));
	}

	private static void glow(Graphics2D g, double x, double y, double w, double h, Color color, int alpha) {
		Graphics2D local = (Graphics2D) g.create();
		local.translate(x, y);
		local.scale(w, h);
		var center = new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
		var edge = new Color(center.getRGB() & 0xFFFFFF, true);
		local.setPaint(new RadialGradientPaint(0F, 0F, 1F, new float[]{0, 1}, new Color[]{center, edge}));
		local.fill(new Rectangle2D.Double(-1, -1, 2, 2));
		local.dispose();
	}

	private static double ease(double value) {
		double t = Math.clamp(value, 0, 1);
		return t * t * (3 - 2 * t);
	}

	private static void opacity(Graphics2D g, double value) {
		g.setComposite(AlphaComposite.SrcOver.derive((float) value));
	}
}
