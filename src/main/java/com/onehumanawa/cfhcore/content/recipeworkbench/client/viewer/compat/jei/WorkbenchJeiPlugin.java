package com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.compat.jei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import net.neoforged.neoforge.fluids.FluidStack;

import com.onehumanawa.cfhcore.content.recipeworkbench.client.editor.RecipeWorkbenchScreen;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.CategoryPreviewScreen;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCatalog;
import com.onehumanawa.cfhcore.content.recipeworkbench.client.viewer.ViewerCategory;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

/** JEI discovers this client integration through its own annotation scan. */
@JeiPlugin
public final class WorkbenchJeiPlugin implements IModPlugin {
	private static final String SOURCE = "JEI";
	private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cfhcore", "recipe_workbench");

	@Override
	public ResourceLocation getPluginUid() {
		return ID;
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration) {
		registration.addGuiScreenHandler(RecipeWorkbenchScreen.class, screen -> {
			Rect2i panel = screen.panelBounds();
			return new WorkbenchBounds(panel.getX(), panel.getY(), panel.getWidth(), panel.getHeight(),
				screen.width, screen.height);
		});
		registration.addGhostIngredientHandler(RecipeWorkbenchScreen.class, new GhostHandler());
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime runtime) {
		ViewerCatalog.register(SOURCE, () -> categories(runtime));
	}

	@Override
	public void onRuntimeUnavailable() {
		ViewerCatalog.unregister(SOURCE);
	}

	private static List<ViewerCategory> categories(IJeiRuntime runtime) {
		IRecipeManager manager = runtime.getRecipeManager();
		return manager.createRecipeCategoryLookup().includeHidden().get()
			.map(category -> describe(runtime, manager, category)).toList();
	}

	private static <R> ViewerCategory describe(IJeiRuntime runtime, IRecipeManager manager, IRecipeCategory<R> category) {
		var type = category.getRecipeType();
		return new ViewerCategory(type.getUid(), category.getTitle(), SOURCE, category.getClass().getName(),
			(graphics, x, y, delta) -> {
				var icon = category.getIcon();
				if (icon != null) {
					icon.draw(graphics, x, y);
				}
			}, () -> {
				IFocusGroup focus = runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
				return manager.createRecipeLookup(type).get().findFirst()
					.flatMap(recipe -> manager.createRecipeLayoutDrawable(category, recipe, focus))
					.map(Preview::new).orElse(null);
			});
	}

	private record Preview(IRecipeLayoutDrawable<?> layout) implements CategoryPreviewScreen.Layout {
		Preview {
			layout.setPosition(0, 0);
		}
		@Override public int width() { return layout.getRect().getWidth(); }
		@Override public int height() { return layout.getRect().getHeight(); }
		@Override public void tick() { layout.tick(); }
		@Override public void draw(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
			layout.drawRecipe(graphics, mouseX, mouseY);
		}
	}

	private record WorkbenchBounds(int guiLeft, int guiTop, int guiXSize, int guiYSize, int screenWidth, int screenHeight)
			implements IGuiProperties {
		@Override
		public Class<? extends Screen> screenClass() {
			return RecipeWorkbenchScreen.class;
		}
	}

	private static final class GhostHandler implements IGhostIngredientHandler<RecipeWorkbenchScreen> {
		@Override
		public <I> List<Target<I>> getTargetsTyped(RecipeWorkbenchScreen screen, ITypedIngredient<I> ingredient,
				boolean doStart) {
			boolean fluid = ingredient.getIngredient() instanceof FluidStack stack && !stack.isEmpty();
			if (!fluid && ingredient.getItemStack().filter(stack -> !stack.isEmpty()).isEmpty()) {
				return List.of();
			}
			List<Rect2i> slots = screen.ghostSlots(fluid);
			List<Target<I>> targets = new ArrayList<>(slots.size());
			for (int index = 0; index < slots.size(); index++) {
				Rect2i slot = slots.get(index);
				if (slot.getWidth() > 0 && slot.getHeight() > 0) {
					Rect2i area = new Rect2i(slot.getX(), slot.getY(), slot.getWidth(), slot.getHeight());
					targets.add(new SlotTarget<>(screen, index, area, fluid));
				}
			}
			return List.copyOf(targets);
		}

		@Override
		public void onComplete() {
			// The editor owns the ghost stacks; JEI owns the drag and its highlights.
		}
	}

	private record SlotTarget<I>(RecipeWorkbenchScreen screen, int index, Rect2i area, boolean fluid)
			implements IGhostIngredientHandler.Target<I> {
		@Override
		public Rect2i getArea() {
			return area;
		}

		@Override
		public void accept(I ingredient) {
			if (Minecraft.getInstance().screen != screen) {
				return;
			}
			List<Rect2i> slots = screen.ghostSlots(fluid);
			if (index >= slots.size()) {
				return;
			}
			Rect2i slot = slots.get(index);
			if (slot.getX() == area.getX() && slot.getY() == area.getY()
					&& slot.getWidth() == area.getWidth() && slot.getHeight() == area.getHeight()) {
				if (fluid && ingredient instanceof FluidStack stack && !stack.isEmpty()) {
					screen.acceptGhost(index, true, BuiltInRegistries.FLUID.getKey(stack.getFluid()));
				} else if (!fluid && ingredient instanceof ItemStack stack && !stack.isEmpty()) {
					screen.acceptGhost(index, false, BuiltInRegistries.ITEM.getKey(stack.getItem()));
				}
			}
		}
	}
}
