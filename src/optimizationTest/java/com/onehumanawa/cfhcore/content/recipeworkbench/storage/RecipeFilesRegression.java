package com.onehumanawa.cfhcore.content.recipeworkbench.storage;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import net.minecraft.resources.ResourceLocation;

/** Exercises the persistence boundary inside the verification working directory only. */
public final class RecipeFilesRegression {
	private RecipeFilesRegression() {
	}

	public static void verify() throws Exception {
		RecipeFiles.validateId(ResourceLocation.parse("cfhcore:workbench/metal/plate"));
		for (String suffix : new String[] {"../plate", "metal//plate", "aux.json", "metal."}) {
			try {
				RecipeFiles.validateId(ResourceLocation.parse("cfhcore:workbench/" + suffix));
				throw new AssertionError("Unsafe recipe path accepted");
			} catch (IllegalArgumentException expected) {
				// Invalid segments must fail before any file is opened.
			}
		}
		try {
			RecipeFiles.read(new ByteArrayInputStream(new byte[30001]));
			throw new AssertionError("Oversize recipe accepted");
		} catch (IllegalArgumentException expected) {
			// Bound reads even when no trustworthy file size is available.
		}
		Path file = Files.createTempFile(Path.of("").toRealPath(), "workbench-regression-", ".json");
		try {
			RecipeFiles.replace(file, RecipeFiles.bytes("{\"a\":1}"));
			RecipeFiles.replace(file, RecipeFiles.bytes("{\"a\":2}"));
			if (!RecipeFiles.read(file).equals("{\"a\":2}")) throw new AssertionError("Atomic replacement failed");
		} finally {
			Files.deleteIfExists(file);
		}
	}
}
