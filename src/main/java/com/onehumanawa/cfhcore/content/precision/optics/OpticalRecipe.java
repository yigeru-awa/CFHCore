package com.onehumanawa.cfhcore.content.precision.optics;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;
import com.onehumanawa.cfhcore.CFHCore;

/** Single-pass optical processing. One physical substrate produces one recorded substrate. */
public final class OpticalRecipe extends SingleItemRecipe {
	public static final int MIN_RPM = 16;

	public enum Operation {
		EXPOSURE("exposure"),
		ANALYSIS("differential_analysis");

		public final ResourceLocation id;
		public final RecipeType<OpticalRecipe> type;
		public final RecipeSerializer<OpticalRecipe> serializer;

		Operation(String path) {
			id = CFHCore.location(path);
			type = RecipeType.simple(id);
			serializer = new Serializer<OpticalRecipe>((group, input, output) ->
				new OpticalRecipe(this, group, input, output)) {};
		}

		public OpticalHeadBlock machine() {
			return this == EXPOSURE ? CFHAllContentRegistries.EXPOSURE_HEAD.get()
				: CFHAllContentRegistries.DIFFERENTIAL_ANALYZER.get();
		}
	}

	private OpticalRecipe(Operation operation, String group, Ingredient input, ItemStack output) {
		super(operation.type, operation.serializer, group, input, output);
		if (output.getCount() != 1) {
			throw new IllegalArgumentException("Optical recipes require exactly one output per input");
		}
	}

	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return ingredient.test(input.item()) && input.item().getCount() <= result.getMaxStackSize();
	}

	public Ingredient input() {
		return ingredient;
	}

	public ItemStack output() {
		return result.copy();
	}
}
