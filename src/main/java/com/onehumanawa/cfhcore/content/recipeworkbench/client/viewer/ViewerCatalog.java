package com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import com.onehumanawa.cfhcore.CFHCore;

/** Definitions published by optional viewer plugins after they register or reload. */
public final class ViewerCatalog {
	private static final Map<String, Supplier<List<ViewerCategory>>> PROVIDERS = new ConcurrentHashMap<>();
	private static final AtomicInteger REVISION = new AtomicInteger();
	private static final Comparator<ViewerCategory> ORDER = Comparator.comparing(ViewerCategory::source)
		.thenComparing(ViewerCategory::id);

	private ViewerCatalog() {
	}

	public static int revision() {
		return REVISION.get();
	}

	public static List<String> sources() {
		return PROVIDERS.keySet().stream().sorted().toList();
	}

	/** Queries category declarations on the client thread, including categories without recipes. */
	public static List<ViewerCategory> categories() {
		List<ViewerCategory> categories = new ArrayList<>();
		for (var entry : PROVIDERS.entrySet()) {
			try {
				categories.addAll(entry.getValue().get());
			} catch (RuntimeException ex) {
				CFHCore.LOGGER.warn("Cannot read {} category definitions", entry.getKey(), ex);
			}
		}
		categories.sort(ORDER);
		return List.copyOf(categories);
	}

	public static void register(String source, Supplier<List<ViewerCategory>> provider) {
		PROVIDERS.put(source, provider);
		REVISION.incrementAndGet();
	}

	public static void unregister(String source) {
		PROVIDERS.remove(source);
		REVISION.incrementAndGet();
	}
}
