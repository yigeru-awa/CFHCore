package com.onehumanawa.cfhcore.compat.emi.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.crafting.RecipeHolder;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.precision.optics.OpticalRecipe;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.TextWidget;
import dev.emi.emi.api.widget.WidgetHolder;

/** Show the head above the material flow without counting the machine as an ingredient. */
final class OpticalEmiRecipe extends BasicEmiRecipe {
	private static final int HINT_Y = 40;
	private static final int LINE_HEIGHT = 10;
	private final EmiStack machine;
	private final List<FormattedCharSequence> hint;

	OpticalEmiRecipe(EmiRecipeCategory category, EmiStack machine, RecipeHolder<OpticalRecipe> recipe) {
		super(category, recipe.id(), 144, HINT_Y);
		this.machine = machine;
		inputs.add(EmiIngredient.of(recipe.value().input()));
		outputs.add(EmiStack.of(recipe.value().output()));
		hint = Minecraft.getInstance().font.split(Component.translatable("cfhcore.precision.mount"), width - 4);
		height += LINE_HEIGHT * hint.size();
	}

	@Override
	public void addWidgets(WidgetHolder widgets) {
		int center = width / 2;
		widgets.addSlot(inputs.getFirst(), center - 47, 15);
		widgets.addSlot(machine, center - 9, 0).drawBack(false);
		widgets.addFillingArrow(center - 12, 16, 2100);
		widgets.addSlot(outputs.getFirst(), center + 25, 11).large(true).recipeContext(this);
		for (int i = 0; i < hint.size(); i++) {
			widgets.addText(hint.get(i), center, HINT_Y + i * LINE_HEIGHT, DSPStyle.MUTED, true)
				.horizontalAlign(TextWidget.Alignment.CENTER);
		}
	}
}
