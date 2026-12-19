package com.onehumanawa.cfhcore.compat.emi.client;

import net.minecraft.world.item.ItemStack;

import net.neoforged.fml.ModList;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStack;

/** Only load the EMI API implementation when the optional recipe browser is present. */
public final class QuestRecipes {
	private QuestRecipes() {}

	public static boolean available() {
		return ModList.get().isLoaded("emi");
	}

	public static void open(ItemStack stack) {
		if (available() && !stack.isEmpty()) {
			Browser.open(stack);
		}
	}

	private static final class Browser {
		private static void open(ItemStack stack) {
			EmiApi.displayRecipes(EmiStack.of(stack));
		}
	}
}
