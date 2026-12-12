package com.onehumanawa.cfhcore.content.recipeworkbench.client.editor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluids;

import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.WorkbenchDropdown.Choice;

/** Build lookups only when the operator explicitly opens a browser. The server supplies the actual source JSON. */
final class WorkbenchCatalog {
	private WorkbenchCatalog() {
	}

	static List<Choice> recipes(ClientLevel level) {
		var recipes = new ArrayList<>(level.getRecipeManager().getOrderedRecipes());
		recipes.sort(Comparator.comparing((RecipeHolder<?> r) -> !owned(r.id())).thenComparing(RecipeHolder::id));
		List<Choice> choices = new ArrayList<>(recipes.size());
		var types = new HashMap<ResourceLocation, String>();
		for (var recipe : recipes) {
			ResourceLocation id = recipe.id();
			ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType());
			String key = id + " " + types.computeIfAbsent(type, value -> RecipeDefinitions.label(value).getString());
			ItemStack icon = ItemStack.EMPTY;
			try {
				icon = recipe.value().getResultItem(level.registryAccess());
				if (!icon.isEmpty()) {
					key += " " + BuiltInRegistries.ITEM.getKey(icon.getItem()) + " " + icon.getHoverName().getString();
				}
			} catch (RuntimeException ignored) {
				// Some dynamic recipes require an input or a server context to produce an item.
				icon = ItemStack.EMPTY;
			}
			choices.add(new Choice(Component.literal(id.toString()), key, choices.size(), icon));
		}
		return choices;
	}

	static boolean owned(ResourceLocation id) {
		return id.getNamespace().equals("cfhcore") && id.getPath().startsWith("workbench/");
	}

	static List<Choice> materials(RecipeDraft.Field field) {
		List<Choice> choices = new ArrayList<>();
		boolean fluid = field.fluid();
		Registry<?> registry = fluid ? BuiltInRegistries.FLUID : BuiltInRegistries.ITEM;
		for (var id : registry.keySet().stream().sorted().toList()) {
			if (fluid ? BuiltInRegistries.FLUID.get(id) == Fluids.EMPTY : BuiltInRegistries.ITEM.get(id) == Items.AIR) {
				continue;
			}
			String value = id.toString();
			ItemStack icon = icon(value, fluid);
			Component name = fluid ? BuiltInRegistries.FLUID.get(id).getFluidType().getDescription()
				: icon.getHoverName();
			choices.add(new Choice(name.copy().append("  /  " + value), value, choices.size(), icon));
		}
		if (field.canTag()) {
			registry.getTagNames().map(TagKey::location).sorted().forEach(id -> {
				String value = "#" + id;
				choices.add(new Choice(Component.literal(value), value, choices.size(), icon(value, fluid)));
			});
		}
		return choices;
	}

	static String normalize(String value, RecipeDraft.Field field) {
		boolean tag = value.startsWith("#");
		String raw = tag ? value.substring(1) : value;
		ResourceLocation id = ResourceLocation.tryParse(raw);
		if (id == null || raw.isBlank() || id.getPath().isEmpty()) {
			return null;
		}
		if (tag) {
			return field.canTag() ? "#" + id : null;
		}
		boolean exists = field.fluid()
			? BuiltInRegistries.FLUID.getOptional(id).filter(fluid -> fluid != Fluids.EMPTY).isPresent()
			: BuiltInRegistries.ITEM.getOptional(id).filter(item -> item != Items.AIR).isPresent();
		return exists ? id.toString() : null;
	}

	static ItemStack icon(String value, boolean fluid) {
		if (value == null) {
			return ItemStack.EMPTY;
		}
		boolean tag = value.startsWith("#");
		ResourceLocation id = ResourceLocation.tryParse(tag ? value.substring(1) : value);
		if (id == null) {
			return ItemStack.EMPTY;
		}
		Item item;
		if (fluid) {
			var liquid = resolve(BuiltInRegistries.FLUID, id, tag);
			item = liquid == null ? null : liquid.getBucket();
		} else {
			item = resolve(BuiltInRegistries.ITEM, id, tag);
		}
		return item == null || item == Items.AIR ? ItemStack.EMPTY : item.getDefaultInstance();
	}

	private static <T> T resolve(Registry<T> registry, ResourceLocation id, boolean tag) {
		if (!tag) {
			return registry.getOptional(id).orElse(null);
		}
		return registry.getTag(TagKey.create(registry.key(), id)).filter(set -> set.size() > 0)
			.map(set -> set.get(0).value()).orElse(null);
	}
}
