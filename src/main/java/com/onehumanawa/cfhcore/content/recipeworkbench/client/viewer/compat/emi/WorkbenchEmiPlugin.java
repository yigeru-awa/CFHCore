package com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.compat.emi;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;

import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.RecipeWorkbenchScreen;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.CategoryPreviewScreen;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCatalog;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCategory;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.EmiRecipeManager;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;

/** The NeoForge EMI runtime discovers this entry point from the mod's annotations. */
@EmiEntrypoint
public final class WorkbenchEmiPlugin implements EmiPlugin {
	private static final String SOURCE = "EMI";

	@Override
	public void register(EmiRegistry registry) {
		registry.addScreenBoundsProvider(RecipeWorkbenchScreen.class, screen -> {
			Rect2i panel = screen.panelBounds();
			return new Bounds(panel.getX(), panel.getY(), panel.getWidth(), panel.getHeight());
		});
		registry.addDragDropHandler(RecipeWorkbenchScreen.class, new GhostHandler());
		ViewerCatalog.register(SOURCE, WorkbenchEmiPlugin::categories);
	}

	private static List<ViewerCategory> categories() {
		EmiRecipeManager manager = EmiApi.getRecipeManager();
		if (manager == null) {
			return List.of();
		}
		return manager.getCategories().stream().map(WorkbenchEmiPlugin::describe).toList();
	}

	private static ViewerCategory describe(EmiRecipeCategory category) {
		return new ViewerCategory(category.getId(), category.getName(), SOURCE, category.getClass().getName(),
			category::render, () -> EmiApi.getRecipeManager().getRecipes(category).stream()
				.findFirst().map(Preview::new).orElse(null));
	}

	private static final class Preview implements CategoryPreviewScreen.Layout, WidgetHolder {
		private final EmiRecipe display;
		private final List<Widget> widgets = new ArrayList<>();

		Preview(EmiRecipe display) {
			this.display = display;
			display.addWidgets(this);
		}

		@Override public int width() { return display.getDisplayWidth(); }
		@Override public int height() { return display.getDisplayHeight(); }
		@Override public int getWidth() { return width(); }
		@Override public int getHeight() { return height(); }
		@Override public <T extends Widget> T add(T widget) {
			widgets.add(widget);
			return widget;
		}
		@Override public void draw(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
			for (Widget widget : widgets) {
				widget.render(graphics, mouseX, mouseY, delta);
			}
		}
	}

	private static final class GhostHandler implements EmiDragDropHandler<RecipeWorkbenchScreen> {
		private static final int GHOST_HIGHLIGHT = 0x55FFBE73;
		private static final int GHOST_HOVER = 0x99FFBE73;

		@Override
		public boolean dropStack(RecipeWorkbenchScreen screen, EmiIngredient ingredient, int mouseX, int mouseY) {
			EmiStack stack = single(ingredient);
			if (stack == null) {
				return false;
			}
			boolean fluid = stack.getKey() instanceof Fluid;
			List<Rect2i> slots = screen.ghostSlots(fluid);
			for (int index = 0; index < slots.size(); index++) {
				Rect2i slot = slots.get(index);
				if (active(slot) && slot.contains(mouseX, mouseY)) {
					ResourceLocation id = stack.getKey() instanceof Fluid liquid ? BuiltInRegistries.FLUID.getKey(liquid)
						: BuiltInRegistries.ITEM.getKey(stack.getItemStack().getItem());
					return screen.acceptGhost(index, fluid, id);
				}
			}
			return false;
		}

		@Override
		public void render(RecipeWorkbenchScreen screen, EmiIngredient ingredient, GuiGraphics graphics, int mouseX,
				int mouseY, float tickDelta) {
			EmiStack stack = single(ingredient);
			if (stack == null) {
				return;
			}
			for (Rect2i slot : screen.ghostSlots(stack.getKey() instanceof Fluid)) {
				if (active(slot)) {
					graphics.fill(slot.getX(), slot.getY(), slot.getX() + slot.getWidth(), slot.getY() + slot.getHeight(),
						slot.contains(mouseX, mouseY) ? GHOST_HOVER : GHOST_HIGHLIGHT);
				}
			}
		}

		private static boolean active(Rect2i slot) {
			return slot.getWidth() > 0 && slot.getHeight() > 0;
		}

		private static EmiStack single(EmiIngredient ingredient) {
			List<EmiStack> stacks = ingredient.getEmiStacks();
			if (stacks.size() != 1 || stacks.getFirst().isEmpty()) {
				return null;
			}
			EmiStack stack = stacks.getFirst();
			return stack.getKey() instanceof Fluid || !stack.getItemStack().isEmpty() ? stack : null;
		}
	}
}
