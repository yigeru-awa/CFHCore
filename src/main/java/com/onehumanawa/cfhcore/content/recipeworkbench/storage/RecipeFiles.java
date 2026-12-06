package com.onehumanawa.cfhcore.content.recipeworkbench.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

import net.minecraft.resources.ResourceLocation;

import net.neoforged.fml.loading.FMLPaths;

/** Filesystem boundary for operator-authored recipes. Never follow links into another tree. */
final class RecipeFiles {
	private static final Pattern DEVICE = Pattern.compile("(?:con|nul|aux|prn|com[1-9]|lpt[1-9])(?:\\..*)?");
	private static final int MAX_BYTES = 30000;
	private static final int MAX_CHARS = 16000;

	private RecipeFiles() {}

	static Path root() {
		return FMLPaths.CONFIGDIR.get().toAbsolutePath().normalize().resolve("cfhcore/recipes");
	}

	static void validateId(ResourceLocation id) {
		if (id == null) throw new IllegalArgumentException("Missing recipe ID");
		for (String segment : (id.getNamespace() + "/" + id.getPath()).split("/", -1)) {
			if (segment.isEmpty() || segment.endsWith(".") || DEVICE.matcher(segment).matches()) {
				throw new IllegalArgumentException("Unsafe recipe ID: " + id);
			}
		}
	}

	static Path ownedPath(ResourceLocation id) throws IOException {
		validateId(id);
		if (!id.getNamespace().equals("cfhcore") || !id.getPath().startsWith("workbench/")) {
			throw new IllegalArgumentException("Recipe is outside cfhcore:workbench/");
		}
		Path file = root().resolve(id.getNamespace()).resolve(id.getPath() + ".json");
		checkPath(file);
		return file;
	}

	static void checkPath(Path path) throws IOException {
		Path current = path.getRoot();
		for (Path relative : path) {
			current = current.resolve(relative);
			if (Files.isSymbolicLink(current) || (Files.exists(current, LinkOption.NOFOLLOW_LINKS)
					&& !current.toRealPath().equals(current))) {
				throw new IllegalArgumentException("Linked recipe path: " + current);
			}
		}
	}

	static byte[] bytes(String text) {
		if (text == null || text.length() > MAX_CHARS || !StandardCharsets.UTF_8.newEncoder().canEncode(text)) {
			throw new IllegalArgumentException("Invalid recipe text");
		}
		byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
		if (bytes.length > MAX_BYTES) throw new IllegalArgumentException("Recipe exceeds byte limit");
		return bytes;
	}

	static String read(InputStream stream) throws IOException {
		try (stream) {
			byte[] bytes = stream.readNBytes(MAX_BYTES + 1);
			if (bytes.length > MAX_BYTES) throw new IllegalArgumentException("Recipe exceeds byte limit");
			String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
			if (text.length() > MAX_CHARS) throw new IllegalArgumentException("Recipe exceeds character limit");
			return text;
		}
	}

	static String read(Path file) throws IOException {
		if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IllegalArgumentException("Not a recipe file");
		return read(Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS));
	}

	static void replace(Path file, byte[] bytes) throws IOException {
		Files.createDirectories(file.getParent());
		checkPath(file);
		Path temp = Files.createTempFile(file.getParent(), ".recipe-", ".tmp");
		try {
			Files.write(temp, bytes);
			Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(temp);
		}
	}
}
