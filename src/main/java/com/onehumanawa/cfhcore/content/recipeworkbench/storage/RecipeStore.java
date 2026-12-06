package com.onehumanawa.cfhcore.content.recipeworkbench.storage;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import net.neoforged.neoforge.common.conditions.ConditionalOps;

import com.onehumanawa.cfhcore.net.RecipeWorkbenchNetwork;

import com.simibubi.create.foundation.recipe.RecipeFinder;
import com.simibubi.create.foundation.recipe.trie.RecipeTrieFinder;

/** Server-thread writes; each reload owns a fresh manager and its own source/ownership index. */
public final class RecipeStore {
	private static final Gson GSON = new Gson();
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Map<RecipeManager, Map<ResourceLocation, Source>> SOURCES = new WeakHashMap<>();

	private RecipeStore() {}

	private record Source(RecipeHolder<?> holder, String json) {}

	private static synchronized Map<ResourceLocation, Source> sources(RecipeManager manager) {
		return SOURCES.computeIfAbsent(manager, ignored -> new HashMap<>());
	}

	private static ResourceLocation resource(ResourceLocation id) {
		return id.withPath("recipe/" + id.getPath() + ".json");
	}

	private static RecipeHolder<?> decode(ResourceLocation id, JsonElement json, DynamicOps<JsonElement> ops) {
		try {
			var result = Recipe.CONDITIONAL_CODEC.parse(ops, json).getOrThrow(IllegalArgumentException::new);
			return new RecipeHolder<>(id, result.orElseThrow(() -> new IllegalArgumentException("Inactive recipe")).carrier());
		} catch (RuntimeException failure) {
			throw new IllegalArgumentException("Cannot decode recipe " + id, failure);
		}
	}

	private static JsonElement parse(String text) {
		try (var reader = new JsonReader(new StringReader(text))) {
			var tree = GSON.getAdapter(JsonElement.class).read(reader);
			if (!tree.isJsonObject() || reader.peek() != JsonToken.END_DOCUMENT) {
				throw new IllegalArgumentException("Expected exactly one recipe object");
			}
			return tree;
		} catch (IOException | RuntimeException failure) {
			throw new IllegalArgumentException("Invalid recipe JSON", failure);
		}
	}

	private static void requireAccess(ServerPlayer player) {
		if (!player.hasPermissions(2)) throw new IllegalArgumentException("Operator permission required");
		if (!player.server.isSameThread()) throw new IllegalStateException("Recipe operation outside server thread");
	}

	/** Atomically persist and publish one validated draft; unchanged active drafts do not notify clients. */
	public static boolean save(ServerPlayer player, ResourceLocation type, ResourceLocation id, String json) throws IOException {
		requireAccess(player);
		Path file = RecipeFiles.ownedPath(id);
		byte[] bytes = RecipeFiles.bytes(json);
		var server = player.server;
		var manager = server.getRecipeManager();
		var previous = manager.byKey(id).orElse(null);
		Source source = sources(manager).get(id);
		if (server.getResourceManager().getResource(resource(id)).isPresent()
				|| (previous != null && (source == null || previous != source.holder()))) {
			throw new IllegalArgumentException("Cannot overwrite original recipe " + id);
		}
		var tree = parse(json);
		if (type == null) throw new IllegalArgumentException("Missing recipe type");
		if (source != null && previous == source.holder() && type.equals(BuiltInRegistries.RECIPE_TYPE.getKey(previous.value().getType()))
				&& parse(source.json()).equals(tree) && Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
				&& RecipeFiles.read(file).equals(source.json())) {
			return false;
		}
		var ops = new ConditionalOps<>(server.registryAccess().createSerializationContext(JsonOps.INSTANCE),
			server.getServerResources().managers().getConditionContext());
		var replacement = decode(id, tree, ops);
		if (!type.equals(BuiltInRegistries.RECIPE_TYPE.getKey(replacement.value().getType()))) {
			throw new IllegalArgumentException("Recipe type does not match selected type");
		}
		var recipes = new ArrayList<>(manager.getOrderedRecipes());
		if (previous == null) recipes.add(replacement);
		else recipes.set(recipes.indexOf(previous), replacement);
		RecipeFiles.replace(file, bytes);
		manager.replaceRecipes(recipes);
		sources(manager).put(id, new Source(replacement, json));
		RecipeFinder.LISTENER.onResourceManagerReload(server.getResourceManager());
		RecipeTrieFinder.LISTENER.onResourceManagerReload(server.getResourceManager());
		RecipeWorkbenchNetwork.sync(server, replacement);
		return true;
	}

	/** Return bounded original JSON for an active recipe, or encode a synthetic recipe with live registry ops. */
	public static String readTemplate(ServerPlayer player, ResourceLocation id) throws IOException {
		requireAccess(player);
		RecipeFiles.validateId(id);
		var manager = player.server.getRecipeManager();
		var holder = manager.byKey(id).orElseThrow(() -> new IllegalArgumentException("Inactive recipe " + id));
		Source source = sources(manager).get(id);
		if (source != null && holder == source.holder()) return source.json();
		var resource = player.server.getResourceManager().getResource(resource(id));
		if (resource.isPresent()) return RecipeFiles.read(resource.get().open());
		String encoded = Recipe.CODEC.encodeStart(player.registryAccess().createSerializationContext(JsonOps.INSTANCE),
			holder.value()).getOrThrow(IllegalArgumentException::new).toString();
		RecipeFiles.bytes(encoded);
		return encoded;
	}

	/** Applied after vanilla parsing so even condition-disabled or malformed datapack resources retain priority. */
	public static void overlay(RecipeManager manager, ResourceManager resources, DynamicOps<JsonElement> ops) {
		var index = sources(manager);
		index.clear();
		Path root = RecipeFiles.root();
		try {
			RecipeFiles.checkPath(root);
			if (Files.notExists(root)) return;
			Path base = root.resolve("cfhcore/workbench");
			RecipeFiles.checkPath(base);
			if (Files.notExists(base)) return;
			var recipes = new ArrayList<>(manager.getOrderedRecipes());
			try (var paths = Files.walk(base)) {
				for (Path file : paths.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
					try {
						String name = base.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
						var id = ResourceLocation.fromNamespaceAndPath("cfhcore", "workbench/" + name.substring(0, name.length() - 5));
						if (manager.byKey(id).isPresent() || resources.getResource(resource(id)).isPresent()) continue;
						String text = RecipeFiles.read(RecipeFiles.ownedPath(id));
						var holder = decode(id, parse(text), ops);
						recipes.add(holder);
						index.put(id, new Source(holder, text));
					} catch (RuntimeException | IOException failure) {
						LOGGER.warn("Skipping workbench recipe {}", file, failure);
					}
				}
			}
			if (!index.isEmpty()) manager.replaceRecipes(recipes);
		} catch (IOException | UncheckedIOException | IllegalArgumentException failure) {
			LOGGER.warn("Cannot load workbench recipes from {}", root, failure);
		}
	}
}
