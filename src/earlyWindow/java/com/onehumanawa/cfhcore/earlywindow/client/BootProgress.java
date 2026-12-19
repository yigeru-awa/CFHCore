package com.onehumanawa.cfhcore.earlywindow.client;

import java.util.List;
import java.util.Locale;

import net.neoforged.fml.loading.progress.ProgressMeter;

/** FML prepends the game reload meter and appends nested mod tasks after EARLY. */
record BootProgress(String task, int current, int steps) {
	static BootProgress read(List<ProgressMeter> meters) {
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
			return new BootProgress("", 0, 0);
		}
		String task = selected.label() == null ? "" : selected.label().getText();
		if (task.isBlank() || selected.name().equals("Minecraft Progress")) {
			task = selected.name();
		}
		return new BootProgress(task, Math.clamp(selected.current(), 0, Math.max(0, selected.steps())), selected.steps());
	}

	String caption(BootText text) {
		if (task.endsWith(": Deferred Queue")) {
			return text.get("queue");
		}
		if (task.startsWith("Found ") && task.endsWith(" mod candidates")) {
			int start = "Found ".length();
			return text.get("found", task.substring(start, task.indexOf(' ', start)));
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
