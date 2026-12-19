package com.onehumanawa.cfhcore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;

/** Inspect the actual archives without linking client classes or loading any optional game mod. */
public final class PackagingRegression {
	private static final String METADATA = "META-INF/neoforge.mods.toml";
	private static final String SERVICES = "META-INF/services/";
	private static final String PROVIDER = SERVICES + "net.neoforged.neoforgespi.earlywindow.ImmediateWindowProvider";
	private static final String EARLY_CLASSES = "com/onehumanawa/cfhcore/earlywindow/";
	private static final Pattern PLACEHOLDER = Pattern.compile("%(?:\\d+\\$)?[sd]");

	private PackagingRegression() {}

	public static void main(String[] args) throws IOException {
		try (var game = new ZipFile(Path.of(args[0]).toFile()); var early = new ZipFile(Path.of(args[1]).toFile())) {
			require(game.getEntry(PROVIDER) == null && game.stream().noneMatch(e -> e.getName().startsWith(EARLY_CLASSES)),
				"Early-window service leaked into the gameplay archive");
			require(early.getEntry(METADATA) == null && early.getEntry(PROVIDER) != null,
				"Early-window service is missing or packaged as a game mod");
			require(early.stream().map(ZipEntry::getName).filter(name -> name.endsWith(".class"))
				.allMatch(name -> name.startsWith(EARLY_CLASSES)), "Gameplay code leaked into the early window");
			checkServices(game);
			checkServices(early);
			checkWorldgen(game);
			checkClasses(game);
			checkTranslations(game, early);
		}
	}

	private static void checkWorldgen(ZipFile game) throws IOException {
		require(game.stream().noneMatch(e -> e.getName().startsWith(".cache/")), "Data generator cache was shipped");
		var preset = JsonParser.parseString(read(game, "data/cfhcore/cfhcore/worldgen/preset/preset.json"));
		require(preset.getAsJsonObject().size() > 0, "Empty world preset");
		var rock = JsonParser.parseString(read(game, "data/cfhcore/tags/block/rock.json")).getAsJsonObject();
		var materials = new HashSet<String>();
		rock.getAsJsonArray("values").forEach(value -> materials.add(value.getAsString()));
		var expected = Set.of("minecraft:stone", "minecraft:andesite", "minecraft:granite", "minecraft:diorite");
		require(materials.equals(expected), "Unexpected default rock tag " + materials);
		require(game.getEntry("data/minecraft/worldgen/noise_settings/overworld.json") != null
			&& game.getEntry("data/minecraft/dimension_type/overworld.json") != null, "Missing overworld settings");
	}

	private static void checkServices(ZipFile jar) throws IOException {
		for (String name : jar.stream().filter(e -> !e.isDirectory()).map(ZipEntry::getName)
				.filter(path -> path.startsWith(SERVICES)).toList()) {
			var providers = read(jar, name).lines().map(line -> line.split("#", 2)[0].strip())
				.filter(line -> !line.isEmpty()).toList();
			require(!providers.isEmpty(), "Empty service descriptor " + name);
			for (String provider : providers) {
				require(jar.getEntry(classPath(provider)) != null, "Missing provider " + provider);
			}
		}
	}

	private static void checkClasses(ZipFile game) throws IOException {
		var metadata = new TomlParser().parse(read(game, METADATA));
		List<UnmodifiableConfig> mods = metadata.get("mods");
		require(mods.size() == 1 && CFHCore.MOD_ID.equals(mods.getFirst().get("modId")), "Unexpected mod ID");
		List<UnmodifiableConfig> entries = metadata.get("mixins");
		var configs = new HashSet<String>();
		var classes = new HashSet<String>();
		for (var entry : entries) {
			String path = entry.get("config");
			require(configs.add(path), "Repeated mixin config " + path);
			JsonObject config = JsonParser.parseString(read(game, path)).getAsJsonObject();
			if (config.has("plugin")) {
				String plugin = config.get("plugin").getAsString();
				require(game.getEntry(classPath(plugin)) != null, "Missing mixin plugin " + plugin);
			}
			String root = config.get("package").getAsString();
			for (String side : List.of("mixins", "client", "server")) {
				if (!config.has(side)) {
					continue;
				}
				for (var relative : config.getAsJsonArray(side)) {
					String file = classPath(root + "." + relative.getAsString());
					require(classes.add(file), "Repeated mixin " + file);
					require(!file.contains("/client/") || side.equals("client"), "Client mixin on common path " + file);
				}
			}
		}
		for (var entry : game.stream().toList()) {
			String path = entry.getName();
			if (path.endsWith(".mixins.json")) {
				require(configs.contains(path), "Missing NeoForge registration for " + path);
			} else if (path.endsWith(".class")) {
				ArchiveClasses.check(game, entry, classes);
			}
		}
		require(classes.isEmpty(), "Missing or invalid mixin classes " + classes);
	}

	private static void checkTranslations(ZipFile game, ZipFile early) throws IOException {
		JsonObject english = null;
		for (String language : List.of("en_us.json", "zh_cn.json")) {
			var strings = JsonParser.parseString(read(game, "assets/cfhcore/lang/" + language)).getAsJsonObject();
			var boot = JsonParser.parseString(read(early, "META-INF/horizonos/" + language)).getAsJsonObject();
			if (english == null) {
				english = strings;
			}
			require(english.keySet().equals(strings.keySet()), "Translation keys differ in " + language);
			var expected = new JsonObject();
			for (String key : strings.keySet()) {
				if (key.startsWith("cfhcore.boot.")) {
					expected.add(key, strings.get(key));
				}
				require(placeholders(strings, key).equals(placeholders(english, key)), "Placeholder mismatch in " + key);
			}
			require(expected.has("cfhcore.boot.brand") && expected.equals(boot), "Incorrect boot strings for " + language);
		}
	}

	private static List<String> placeholders(JsonObject strings, String key) {
		return PLACEHOLDER.matcher(strings.get(key).getAsString()).results().map(match -> match.group()).toList();
	}

	private static String classPath(String name) {
		return name.replace('.', '/') + ".class";
	}

	private static String read(ZipFile jar, String path) throws IOException {
		var entry = jar.getEntry(path);
		require(entry != null, "Missing " + path + " in " + jar.getName());
		try (var stream = jar.getInputStream(entry)) {
			return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private static void require(boolean valid, String message) {
		if (!valid) {
			throw new AssertionError(message);
		}
	}
}
