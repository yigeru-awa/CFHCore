package com.onehumanawa.cfhcore.compat.jei.client;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import com.onehumanawa.cfhcore.content.precision.optics.OpticalRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;

/** Display the synchronized machine recipe, including its output drive's material component. */
final class OpticalCategory implements IRecipeCategory<RecipeHolder<OpticalRecipe>> {
	final OpticalRecipe.Operation operation;
	private final RecipeType<RecipeHolder<OpticalRecipe>> type;
	private final Component title;
	private final IDrawable icon;

	OpticalCategory(OpticalRecipe.Operation operation, IGuiHelper gui) {
		this.operation = operation;
		type = RecipeType.createFromVanilla(operation.type);
		title = operation.machine().getName();
		icon = gui.createDrawableItemStack(new ItemStack(operation.machine()));
	}

	@Override
	public RecipeType<RecipeHolder<OpticalRecipe>> getRecipeType() {
		return type;
	}

	@Override
	public Component getTitle() {
		return title;
	}

	@Override
	public IDrawable getIcon() {
		return icon;
	}

	@Override
	public int getWidth() {
		return 142;
	}

	@Override
	public int getHeight() {
		return 50;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<OpticalRecipe> recipe, IFocusGroup focuses) {
		builder.addInputSlot(27, 3).setStandardSlotBackground().addIngredients(recipe.value().input());
		builder.addOutputSlot(99, 3).setStandardSlotBackground().addItemStack(recipe.value().output());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<OpticalRecipe> recipe, IFocusGroup focuses) {
		builder.addRecipeArrowWidget().setPosition(59, 3);
		builder.addText(Component.translatable("cfhcore.precision.mount"), 138, 24)
			.setPosition(2, 26).setTextAlignment(HorizontalAlignment.CENTER);
	}
}
