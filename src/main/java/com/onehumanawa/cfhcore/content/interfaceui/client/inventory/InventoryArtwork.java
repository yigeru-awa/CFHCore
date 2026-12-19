package com.onehumanawa.cfhcore.content.interfaceui.client.inventory;

import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.HorseInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.gui.screens.inventory.SmokerScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractFurnaceMenu;

import com.onehumanawa.cfhcore.content.interfaceui.client.CookingRecipeArtwork;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;

/** Storage glass behind the actual container slots. Minecraft still owns all items, models, labels and input. */
public final class InventoryArtwork {
	private static final Map<Class<?>, String> STOCK = Map.ofEntries(
		Map.entry(InventoryScreen.class, "inventory"), Map.entry(CreativeModeInventoryScreen.class, "creative_inventory/tab_"),
		Map.entry(ContainerScreen.class, "generic_54"), Map.entry(CraftingScreen.class, "crafting_table"),
		Map.entry(FurnaceScreen.class, "furnace"), Map.entry(BlastFurnaceScreen.class, "blast_furnace"),
		Map.entry(SmokerScreen.class, "smoker"), Map.entry(AnvilScreen.class, "anvil"),
		Map.entry(BeaconScreen.class, "beacon"), Map.entry(BrewingStandScreen.class, "brewing_stand"),
		Map.entry(CartographyTableScreen.class, "cartography_table"), Map.entry(CrafterScreen.class, "crafter"),
		Map.entry(DispenserScreen.class, "dispenser"), Map.entry(EnchantmentScreen.class, "enchanting_table"),
		Map.entry(GrindstoneScreen.class, "grindstone"), Map.entry(HopperScreen.class, "hopper"),
		Map.entry(HorseInventoryScreen.class, "horse"), Map.entry(LoomScreen.class, "loom"),
		Map.entry(MerchantScreen.class, "villager"), Map.entry(ShulkerBoxScreen.class, "shulker_box"),
		Map.entry(SmithingScreen.class, "smithing"), Map.entry(StonecutterScreen.class, "stonecutter"));
	private static final String BASE = "textures/gui/container/";
	private static final String COOKING_POT = "vectorwing.farmersdelight.client.gui.CookingPotScreen";
	private static final String CURIOS = "top.theillusivec4.curios.client.gui.CuriosScreen";
	private static final ResourceLocation COOKING_POT_SHELL = ResourceLocation.fromNamespaceAndPath("farmersdelight", "textures/gui/cooking_pot.png");
	private static final Component INVENTORY = Component.translatable("container.inventory");
	// Only the render thread accesses this scope, and nested draws restore their previous frame.
	private static Pass current;
	private static final int[] FLAME_LEFT = {7, 7, 6, 6, 5, 4, 4, 3, 2, 1, 1, 1, 2, 4};
	private static final int[] FLAME_RIGHT = {8, 9, 9, 10, 10, 10, 11, 12, 12, 13, 13, 13, 12, 10};

	private InventoryArtwork() {
	}

	public static void background(AbstractContainerScreen<?> screen, Runnable nativeBackground) {
		Pass prior = current;
		String stock = STOCK.get(screen.getClass());
		current = stock == null && !usesPackShell(screen) ? null : new Pass(screen, stock);
		try {
			nativeBackground.run();
		} finally {
			current = prior;
		}
	}

	public static boolean shell(GuiGraphics graphics, ResourceLocation id, int x, int y, int z, int w, int h, float u, float v) {
		Pass pass = current;
		if (pass == null || !pass.matches(id, w, h, u, v)) {
			return false;
		}
		if (!pass.painted) {
			pass.painted = true;
			paint(graphics, pass.screen, x, y, z, w, pass.screen.getYSize());
		}
		return true;
	}

	/** Only suppress native progress sprites after their replacement panel was drawn. */
	public static boolean furnaceOverlay(ResourceLocation sprite) {
		Pass pass = current;
		if (pass == null || !pass.painted || !(pass.screen.getMenu() instanceof AbstractFurnaceMenu)
				|| !sprite.getNamespace().equals("minecraft")) {
			return false;
		}
		String prefix = "container/" + pass.id + "/";
		return sprite.getPath().equals(prefix + "lit_progress") || sprite.getPath().equals(prefix + "burn_progress");
	}

	private static void furnace(OrbitalGeometry g, AbstractFurnaceMenu menu, int x, int y) {
		// The stock shell normally supplies the empty silhouettes behind both cropped sprites.
		int fuel = Math.clamp((int) Math.ceil(menu.getLitProgress() * 14), 0, 14);
		int progress = Math.clamp((int) Math.ceil(menu.getBurnProgress() * 24), 0, 24);
		for (int row = 0; row < 14; row++) {
			int left = FLAME_LEFT[row];
			int right = FLAME_RIGHT[row];
			int ink = row < 14 - fuel ? DSPStyle.LINE : DSPStyle.BAR;
			g.rect(x + 57 + left, y + 36 + row, right - left, 1, ink);
			if (row >= 4 && row <= 7) {
				g.rect(x + 59, y + 36 + row, 1, 1, ink);
			}
		}
		for (int col = 0; col < 24; col++) {
			int half = col < 16 ? 2 : 24 - col;
			g.rect(x + 79 + col, y + 42 - half, 1, half * 2, col < progress ? DSPStyle.SIGNAL : DSPStyle.LINE);
		}
	}

	public static boolean usesShell(AbstractContainerScreen<?> screen) {
		return (STOCK.containsKey(screen.getClass()) && screen.getClass() != CreativeModeInventoryScreen.class) || usesPackShell(screen);
	}

	private static boolean usesPackShell(AbstractContainerScreen<?> screen) {
		String name = screen.getClass().getName();
		return name.equals(COOKING_POT) || name.equals(CURIOS);
	}

	public static boolean isCreativeShell(ResourceLocation id) {
		return id.getNamespace().equals("minecraft") && switch (id.getPath()) {
			case BASE + "creative_inventory/tab_items.png", BASE + "creative_inventory/tab_item_search.png",
				BASE + "creative_inventory/tab_inventory.png" -> true;
			default -> false;
		};
	}

	private static void paint(GuiGraphics graphics, AbstractContainerScreen<?> screen, int x, int y, int z, int w, int h) {
		Class<?> type = screen.getClass();
		int head = type == InventoryScreen.class ? StorageGlass.headerHeight(y) : 0;
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		if (type.getName().equals(COOKING_POT)) {
			CookingRecipeArtwork.station(g, x, y, w, h);
		} else {
			StorageGlass.window(g, x, y - head, w, h + head);
			if (head > 0) {
				g.glow(x + 19, y - head * .5F, 14, head * .5F, 0x273CFFF3);
				g.beam(x + 2, y - .6F, w - 4, .8F, DSPStyle.LINE_SOFT);
			}
			if (head == 0) {
				StorageGlass.marks(g, x + w - 5, y + 3);
			}
			if (screen.getMenu() instanceof AbstractFurnaceMenu menu) {
				furnace(g, menu, x, y);
			} else if (type == InventoryScreen.class || type.getName().equals(CURIOS)) {
				StorageGlass.grid(g, x + 25, y + 7, 51, 72);
				flow(g, x + 136, y + 36, 13);
			} else if (screen instanceof CreativeModeInventoryScreen creative) {
				if (creative.isInventoryOpen()) {
					StorageGlass.grid(g, x + 72, y + 5, 34, 45);
				} else {
					StorageGlass.grid(g, x + 174, y + 17, 14, 91);
				}
			} else if (type == CraftingScreen.class) {
				flow(g, x + 91, y + 43, 20);
			} else if (type == AnvilScreen.class || type == GrindstoneScreen.class || type == SmithingScreen.class) {
				int start = type == GrindstoneScreen.class ? 95 : type == AnvilScreen.class ? 102 : 68;
				int row = type == GrindstoneScreen.class ? 41 : type == AnvilScreen.class ? 55 : 56;
				flow(g, x + start, y + row, 19);
			} else if (type == MerchantScreen.class) {
				StorageGlass.grid(g, x + 4, y + 16, 102, h - 22);
			} else if (type == StonecutterScreen.class || type == LoomScreen.class) {
				StorageGlass.grid(g, x + 50, y + 13, 82, 57);
			}
		}
		StorageGlass.bays(g, screen.getMenu().slots, x, y, w, h);
		if (screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
			// The original inventory texture, rather than a native item, marks the destroy slot.
			int sx = x + 173;
			int sy = y + 112;
			g.line(sx + 5, sy + 5, sx + 11, sy + 11, 1.2F, DSPStyle.ERROR);
			g.line(sx + 5, sy + 11, sx + 11, sy + 5, 1.2F, DSPStyle.ERROR);
		}
		g.finish();
		if (head > 0) {
			DSPButton.label(graphics, Minecraft.getInstance().font, INVENTORY,
				x + StorageGlass.TITLE_OFFSET, y - head * .5F, w - StorageGlass.TITLE_OFFSET - 6, 1, DSPStyle.TEXT, false);
		}
	}

	private static void flow(OrbitalGeometry g, int x, int y, int width) {
		g.horizontal(x, y - .5F, width, 1, 0x0072DCE9, DSPStyle.SIGNAL);
		g.line(x + width - 3, y - 2.5F, x + width, y, 1, DSPStyle.SIGNAL_SOFT);
		g.line(x + width - 3, y + 2.5F, x + width, y, 1, DSPStyle.SIGNAL_SOFT);
	}

	private static final class Pass {
		private final AbstractContainerScreen<?> screen;
		private final String id;
		private boolean painted;

		private Pass(AbstractContainerScreen<?> screen, String id) {
			this.screen = screen;
			this.id = id;
		}

		private boolean matches(ResourceLocation texture, int w, int h, float u, float v) {
			if (u != 0F) {
				return false;
			}
			if (id == null) {
				return v == 0F && h == screen.getYSize() && (screen.getClass().getName().equals(CURIOS)
					? w == 176 && texture.equals(AbstractContainerScreen.INVENTORY_LOCATION)
					: w == screen.getXSize() && texture.equals(COOKING_POT_SHELL));
			}
			if (!texture.getNamespace().equals("minecraft") || w != screen.getXSize()) {
				return false;
			}
			if (screen instanceof CreativeModeInventoryScreen) {
				return v == 0F && h == screen.getYSize() && isCreativeShell(texture);
			}
			if (!texture.getPath().equals(BASE + id + ".png")) {
				return false;
			}
			if (screen.getClass() == ContainerScreen.class) {
				return v == 0F && h == screen.getYSize() - 97 || painted && v == 126 / 256F && h == 96;
			}
			return v == 0F && h == screen.getYSize();
		}
	}
}
