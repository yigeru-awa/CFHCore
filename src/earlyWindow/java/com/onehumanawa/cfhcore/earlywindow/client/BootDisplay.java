package com.onehumanawa.cfhcore.earlywindow.client;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.List;
import java.util.Locale;

import org.lwjgl.opengl.GL32C;

import net.neoforged.fml.earlydisplay.RenderElement.DisplayContext;
import net.neoforged.fml.loading.progress.ProgressMeter;
import net.neoforged.fml.loading.progress.StartupNotificationManager;

/** Shared by the scheduler and the game thread in sequence, across FML's render-lock handoff. */
final class BootDisplay {
	private final long start = System.nanoTime();
	private final String minecraft;
	private long animationStart;
	private long nextPaint;
	private BootScene scene;
	private BufferedImage frame;

	BootDisplay(String minecraft) {
		this.minecraft = minecraft;
	}

	void paint(DisplayContext context, int texture) {
		long now = System.nanoTime();
		if (frame == null || frame.getWidth() != context.scaledWidth() || frame.getHeight() != context.scaledHeight()) {
			frame = new BufferedImage(context.scaledWidth(), context.scaledHeight(), BufferedImage.TYPE_INT_ARGB);
			scene = new BootScene(minecraft, BootText.load());
			animationStart = System.nanoTime();
			nextPaint = 0;
		}
		if (nextPaint == 0 || now >= nextPaint) {
			Runtime vm = Runtime.getRuntime();
			Progress progress = Progress.read(StartupNotificationManager.getCurrentProgress());
			now = System.nanoTime();
			scene.draw(frame, (now - animationStart) * 1e-9, (now - start) * 1e-9, progress,
					(vm.totalMemory() - vm.freeMemory()) >> 20, vm.maxMemory() >> 20);
			nextPaint = now + 33_000_000L;
		}
		upload(texture, frame);
	}

	/**
	 * Both FML blits use the first texture row as the top of the image. Upload into its existing color attachment
	 * after the clear, keeping the caller's texture unit, pixel layout, shader and VAO intact.
	 */
	private static void upload(int texture, BufferedImage frame) {
		int previous = GL32C.glGetInteger(GL32C.GL_TEXTURE_BINDING_2D);
		int row = GL32C.glGetInteger(GL32C.GL_UNPACK_ROW_LENGTH);
		int x = GL32C.glGetInteger(GL32C.GL_UNPACK_SKIP_PIXELS);
		int y = GL32C.glGetInteger(GL32C.GL_UNPACK_SKIP_ROWS);
		int alignment = GL32C.glGetInteger(GL32C.GL_UNPACK_ALIGNMENT);
		int unpack = GL32C.glGetInteger(GL32C.GL_PIXEL_UNPACK_BUFFER_BINDING);
		try {
			GL32C.glBindTexture(GL32C.GL_TEXTURE_2D, texture);
			GL32C.glBindBuffer(GL32C.GL_PIXEL_UNPACK_BUFFER, 0);
			GL32C.glPixelStorei(GL32C.GL_UNPACK_ROW_LENGTH, 0);
			GL32C.glPixelStorei(GL32C.GL_UNPACK_SKIP_PIXELS, 0);
			GL32C.glPixelStorei(GL32C.GL_UNPACK_SKIP_ROWS, 0);
			GL32C.glPixelStorei(GL32C.GL_UNPACK_ALIGNMENT, 4);
			int[] pixels = ((DataBufferInt) frame.getRaster().getDataBuffer()).getData();
			GL32C.glTexSubImage2D(GL32C.GL_TEXTURE_2D, 0, 0, 0, frame.getWidth(), frame.getHeight(),
					GL32C.GL_BGRA, GL32C.GL_UNSIGNED_INT_8_8_8_8_REV, pixels);
		} finally {
			GL32C.glPixelStorei(GL32C.GL_UNPACK_ALIGNMENT, alignment);
			GL32C.glPixelStorei(GL32C.GL_UNPACK_SKIP_ROWS, y);
			GL32C.glPixelStorei(GL32C.GL_UNPACK_SKIP_PIXELS, x);
			GL32C.glPixelStorei(GL32C.GL_UNPACK_ROW_LENGTH, row);
			GL32C.glBindBuffer(GL32C.GL_PIXEL_UNPACK_BUFFER, unpack);
			GL32C.glBindTexture(GL32C.GL_TEXTURE_2D, previous);
		}
	}

	/** FML prepends the game reload meter and appends nested mod tasks after EARLY. */
	record Progress(String task, int current, int steps) {
		static Progress read(List<ProgressMeter> meters) {
			ProgressMeter selected = null;
			for (ProgressMeter meter : meters) {
				if (meter.name().equals("Minecraft Progress")) {
					selected = meter;
					break;
				}
				if (selected == null || meter.steps() > 0 || selected.steps() <= 0) {
					selected = meter;
				}
			}
			if (selected == null) {
				return new Progress("", 0, 0);
			}
			String task = selected.label() == null ? "" : selected.label().getText();
			if (task.isBlank() || selected.name().equals("Minecraft Progress")) {
				task = selected.name();
			}
			return new Progress(task, Math.clamp(selected.current(), 0, Math.max(0, selected.steps())), selected.steps());
		}

		String caption(BootText text) {
			if (task.endsWith(": Deferred Queue")) {
				return text.get("queue");
			}
			if (task.startsWith("Found ") && task.endsWith(" mod candidates")) {
				return text.get("found", task.split(" ")[1]);
			}
			if (task.startsWith("Loaded language provider ")) {
				return text.get("languages");
			}
			return switch (task.toLowerCase(Locale.ROOT)) {
				case "", "early", "bootstrapping minecraft" -> text.get("boot");
				case "minecraft progress" -> text.get(current == steps ? "ready" : "load");
				case "discovering mod files", "scanning mod candidates" -> text.get("scan");
				case "loading bootstrap resources" -> text.get("waiting");
				case "launching minecraft" -> text.get("game");
				case "initializing game graphics" -> text.get("init");
				case "mod construction", "loading mods" -> text.get("mods");
				case "common setup", "sided setup" -> text.get("setup");
				case "config loading" -> text.get("config");
				case "registration events" -> text.get("events");
				case "registry initialization" -> text.get("registry");
				case "enqueue imc", "process imc" -> text.get("messages");
				case "network registry lock" -> text.get("network");
				case "loading language providers" -> text.get("languages");
				default -> task;
			};
		}
	}
}
