package com.onehumanawa.cfhcore.earlywindow.client;

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.neoforged.fml.loading.FMLPaths;

/** Only local resources are available until the Minecraft language manager has been created. */
final class BootText {
	private static final Font DEFAULT = new Font(Font.DIALOG, Font.PLAIN, 14);
	private static final Font SMALL = DEFAULT.deriveFont(12F);
	private final JsonObject translations;
	private final Font han;
	private final Font smallHan;

	private BootText(JsonObject translations, Font han) {
		this.translations = translations;
		this.han = han == null ? null : han.deriveFont(14F);
		this.smallHan = han == null ? null : han.deriveFont(12F);
	}

	static BootText load() {
		String language = Locale.getDefault().getLanguage();
		Path options = FMLPaths.GAMEDIR.get().resolve("options.txt");
		if (Files.isRegularFile(options)) {
			try (var lines = Files.lines(options)) {
				language = lines.filter(line -> line.startsWith("lang:")).map(line -> line.substring(5))
						.findFirst().orElse(language);
			} catch (IOException ignored) {
				// A new installation can start before its first options file is written.
			}
		}
		return load(language.startsWith("zh"));
	}

	static BootText load(boolean chinese) {
		try (var input = resource(chinese ? "zh_cn.json" : "en_us.json");
				var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
			JsonObject labels = JsonParser.parseReader(reader).getAsJsonObject();
			Font font = null;
			if (chinese) {
				try (var stream = resource("orbit_han.ttf")) {
					font = Font.createFont(Font.TRUETYPE_FONT, stream);
				}
			}
			return new BootText(labels, font);
		} catch (IOException | FontFormatException failure) {
			throw new IllegalStateException("Cannot load HorizonOS resources", failure);
		}
	}

	private static InputStream resource(String name) {
		return Objects.requireNonNull(BootText.class.getResourceAsStream("/META-INF/horizonos/" + name), name);
	}

	String get(String key, Object... arguments) {
		String pattern = translations.get("cfhcore.boot." + key).getAsString();
		return arguments.length == 0 ? pattern : String.format(Locale.ROOT, pattern, arguments);
	}

	Font caption(String value, boolean small) {
		if (han != null && han.canDisplayUpTo(value) == -1) {
			return small ? smallHan : han;
		}
		return small ? SMALL : DEFAULT;
	}
}
