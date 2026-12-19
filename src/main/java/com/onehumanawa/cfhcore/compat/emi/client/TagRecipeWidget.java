package com.onehumanawa.cfhcore.compat.emi.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.locale.Language;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.jemi.JemiUtil;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.common.gui.JeiTooltip;

/** One native JEI layout instead of JEMI's unpositioned copies of the tag slots. */
public final class TagRecipeWidget extends SlotWidget {
	private final IRecipeLayoutDrawable<?> layout;
	private final Bounds area;
	private int mouseX = -1;
	private int mouseY = -1;

	public TagRecipeWidget(IRecipeLayoutDrawable<?> layout) {
		super(EmiStack.EMPTY, 0, 0);
		this.layout = layout;
		layout.setPosition(0, 0);
		area = new Bounds(0, 0, layout.getRect().getWidth(), layout.getRect().getHeight());
	}

	@Override
	public Bounds getBounds() {
		return area;
	}

	@Override
	public void render(GuiGraphics graphics, int x, int y, float delta) {
		mouseX = x;
		mouseY = y;
		layout.drawRecipe(graphics, x, y);
	}

	@Override
	public boolean shouldDrawSlotHighlight(int x, int y) {
		return false; // JEI highlights only the actual hovered slot, not the entire layout.
	}

	@Override
	public EmiIngredient getStack() {
		return layout.getRecipeSlotUnderMouse(mouseX, mouseY)
			.flatMap(IRecipeSlotDrawable::getDisplayedIngredient).map(JemiUtil::getStack).orElse(EmiStack.EMPTY);
	}

	@Override
	public List<ClientTooltipComponent> getTooltip(int x, int y) {
		if (!area.contains(x, y)) {
			return List.of();
		}
		JeiTooltip tooltip = new JeiTooltip();
		layout.getTooltip(tooltip, x, y);
		return tooltip.getLines().stream().map(line -> line.map(
			text -> ClientTooltipComponent.create(Language.getInstance().getVisualOrder(text)),
			ClientTooltipComponent::create)).toList();
	}

	public boolean scroll(double x, double y, double horizontal, double vertical) {
		return layout.isMouseOver(x, y) && layout.getInputHandler().handleMouseScrolled(x, y, horizontal, vertical);
	}
}
