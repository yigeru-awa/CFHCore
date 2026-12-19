package com.onehumanawa.cfhcore.compat.emi.client;

import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;
import com.onehumanawa.cfhcore.content.precision.analysis.Metal;
import com.onehumanawa.cfhcore.content.precision.optics.OpticalRecipe.Operation;
import com.onehumanawa.cfhcore.content.processing.RetiredItems;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiStack;

@EmiEntrypoint
public final class ProcessingPlugin implements EmiPlugin {
	@Override
	public void register(EmiRegistry registry) {
		registry.removeEmiStacks(stack -> RetiredItems.blocked(stack.getId())
			|| RetiredItems.blocked(stack.getItemStack()));
		registry.setDefaultComparison(CFHAllContentRegistries.REFERENCE_DISK.get(),
			Comparison.compareData(stack -> stack.getOrDefault(CFHAllContentRegistries.REFERENCE_METAL, Metal.IRON)));

		// JEMI skips JEI categories from namespaces with a native EMI plugin.
		for (var operation : Operation.values()) {
			var machine = EmiStack.of(operation.machine());
			var category = new EmiRecipeCategory(operation.id, machine) {
				@Override
				public Component getName() {
					return machine.getName();
				}
			};
			registry.addCategory(category);
			registry.addWorkstation(category, machine);
			for (var recipe : registry.getRecipeManager().getAllRecipesFor(operation.type)) {
				registry.addRecipe(new OpticalEmiRecipe(category, machine, recipe));
			}
		}
	}
}
