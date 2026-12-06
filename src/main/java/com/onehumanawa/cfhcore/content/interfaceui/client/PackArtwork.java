package com.onehumanawa.cfhcore.content.interfaceui.client;

import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;

/** Exact compatibility rules for the GUI assets shipped by the installed pack, not an atlas-wide recolor. */
public final class PackArtwork {
	private static final String GUI = "textures/gui/";
	private static final Set<String> VIEWER_PANELS = Set.of("gui_background_v2", "single_recipe_background_v2",
		"ingredient_list_background_v2", "bookmark_list_background_v2", "recipe_preview_background_v2",
		"interactive_ingredient_tooltip_background", "completion_overlay_background");
	private static final Set<String> VIEWER_WELLS = Set.of("slot", "output_slot", "ingredient_list_slot_background_v2",
		"bookmark_list_slot_background_v2", "recipe_catalyst_slot_background_v2", "search_background_v2",
		"scrollbar_background_v2");
	private static final Set<String> VIEWER_CONTROLS = Set.of("button_enabled_v2", "button_highlight_v2", "button_disabled_v2",
		"button_pressed_v2", "button_pressed_highlight_v2", "scrollbar_marker_v2", "tab_selected", "tab_unselected",
		"catalyst_tab_v2", "recipe_options_tab_v2");

	private PackArtwork() {
	}

	public static boolean atlas(GuiGraphics graphics, ResourceLocation id, int x, int y, int z, int w, int h) {
		if (w <= 0 || h <= 0) {
			return false;
		}
		String sprite = id.getPath();
		if (id.getNamespace().equals("polymorph") && (sprite.equals("output_button") || sprite.equals("current_output")
				|| sprite.equals("output_button_highlighted") || sprite.equals("current_output_highlighted"))) {
			plate(graphics, x, y, z, w, h, true, sprite.endsWith("highlighted"));
			return true;
		}
		if (!id.getNamespace().equals("jei")) {
			return false;
		}
		if (VanillaRecipeArtwork.jeiSprite(graphics, sprite, x, y, z, w, h, w, h, 0, 0)) {
			return true;
		}
		if (VIEWER_PANELS.contains(sprite)) {
			plate(graphics, x, y, z, w, h, false, false);
		} else if (VIEWER_WELLS.contains(sprite)) {
			plate(graphics, x, y, z, w, h, true, sprite.equals("output_slot"));
		} else if (VIEWER_CONTROLS.contains(sprite)) {
			CommandControls.surface(graphics, x, y, z, w, h, !sprite.contains("disabled"),
				sprite.contains("highlight") || sprite.equals("tab_selected") || sprite.contains("pressed"), 1);
		} else {
			return false;
		}
		return true;
	}

	public static boolean croppedSprite(GuiGraphics graphics, ResourceLocation id, int x, int y, int z, int w, int h,
			int sourceWidth, int sourceHeight, int u, int v) {
		return id.getNamespace().equals("jei")
			&& VanillaRecipeArtwork.jeiSprite(graphics, id.getPath(), x, y, z, w, h, sourceWidth, sourceHeight, u, v);
	}

	public static boolean direct(GuiGraphics graphics, ResourceLocation id, int x, int y, int z, int w, int h,
			float u0, float v0, float u1, float v1) {
		if (w <= 0 || h <= 0) {
			return false;
		}
		String path = id.getPath();
		return switch (id.getNamespace()) {
			case "create" -> SchematicArtwork.draw(graphics, path, x, y, z, w, h, u0, v0, u1, v1)
				|| create(graphics, path, x, y, z, w, h, u0, v0);
			case "emi" -> EmiRecipeArtwork.draw(graphics, path, x, y, z, w, h, u0, v0, u1, v1);
			case "minecraft" -> VanillaRecipeArtwork.vanillaCrop(graphics, path, x, y, z, w, h, u0, v0, u1, v1);
			case "farmersdelight" -> CookingRecipeArtwork.draw(graphics, path, x, y, z, w, h, u0, v0, u1, v1);
			case "cloth-config2" -> cloth(graphics, path, x, y, z, w, h);
			case "curios" -> curios(graphics, path, x, y, z, w, h, u0, v0);
			default -> false;
		};
	}

	private static boolean create(GuiGraphics graphics, String path, int x, int y, int z, int w, int h, float u, float v) {
		if (path.equals(GUI + "widgets.png") && w == 18 && h == 18 && v == 0F) {
			// The icon is drawn separately by the button; retain it and all native interaction states.
			int offset = Math.round(u * 256);
			if (offset == 0 || offset == 18 || offset == 36 || offset == 72 || offset == 90) {
				CommandControls.surface(graphics, x, y, z, w, h, offset != 90, offset == 18 || offset == 36 || offset == 72, 1);
				return true;
			}
		}
		if (path.equals(GUI + "jei/widgets.png") && w == 18 && h == 18
				&& (u == 0F && v == 0F || v == 156 / 256F && (u == 0F || u == 20 / 256F))) {
			plate(graphics, x, y, z, w, h, true, v != 0F);
			return true;
		}
		Machine machine = machine(path, u, v, w, h);
		if (machine != null) {
			machinePanel(graphics, machine, x, y, z, w, h);
			return true;
		}
		if (!path.equals(GUI + "player_inventory.png") || u != 0F || v != 0F || w != 176 || h != 108) {
			return false;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		panel(g, x, y, w, 101, false);
		// The base class draws the player inventory caption in dark ink. Keep a contrasting label rail.
		g.rect(x + 5, y + 3, w - 10, 12, 0xFFABC7BE);
		for (int row = 0; row < 4; row++) {
			for (int col = 0; col < 9; col++) {
				well(g, x + 7 + col * 18, y + (row == 3 ? 81 : 23 + row * 18), 18, 18, false);
			}
		}
		g.finish();
		return true;
	}

	private static Machine machine(String path, float u, float v, int w, int h) {
		return switch (path) {
			case GUI + "filters.png" -> u == 0F && v == 0F && w == 214 && h == 99 ? Machine.FILTER
				: u == 0F && v == 99 / 256F && w == 241 && h == 85 ? Machine.ATTRIBUTE : null;
			case GUI + "filters_2.png" -> u == 0F && v == 0F && w == 218 && h == 79 ? Machine.PACKAGE : null;
			case GUI + "toolbox.png" -> u == 0F && v == 0F && w == 188 && h == 171 ? Machine.TOOLBOX : null;
			default -> null;
		};
	}

	private static void machinePanel(GuiGraphics graphics, Machine machine, int x, int y, int z, int w, int h) {
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		panel(g, x, y, w - 8, h, false);
		g.rect(x + 4, y + 2, w - 16, 13, 0xFFABC7BE);
		g.rect(x + 6, y + h - 29, w - 20, .8F, OrbitalStyle.LINE);
		if (machine == Machine.ATTRIBUTE || machine == Machine.PACKAGE) {
			boolean attributes = machine == Machine.ATTRIBUTE;
			well(g, x + (attributes ? 42 : 37), y + (attributes ? 24 : 22), w - (attributes ? 101 : 57), 18, false);
		}
		if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen) {
			int left = screen.getGuiLeft();
			int top = screen.getGuiTop();
			for (int i = 0; i < screen.getMenu().slots.size(); i++) {
				// The toolbox stacks four logical slots at each of its eight visible positions.
				if (machine == Machine.TOOLBOX && i < 32 && i % 4 != 0) {
					continue;
				}
				Slot slot = screen.getMenu().slots.get(i);
				int sx = left + slot.x;
				int sy = top + slot.y;
				if ((slot.isActive() || machine == Machine.TOOLBOX && i < 32) && sx >= x + 3 && sy >= y + 17
						&& sx + 17 <= x + w - 8 && sy + 17 <= y + h) {
					well(g, sx - 1, sy - 1, 18, 18, false);
				}
			}
		}
		g.finish();
	}

	private enum Machine { FILTER, ATTRIBUTE, PACKAGE, TOOLBOX }

	private static boolean cloth(GuiGraphics graphics, String path, int x, int y, int z, int w, int h) {
		if (!path.equals(GUI + "vertical_header_separator.png") && !path.equals(GUI + "vertical_footer_separator.png")) {
			return false;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		if (w <= h) {
			g.rect(x + w / 2F, y, .8F, h, OrbitalStyle.LINE);
		} else {
			g.rect(x, y + h / 2F, w, .8F, OrbitalStyle.LINE);
		}
		g.finish();
		return true;
	}

	private static boolean curios(GuiGraphics graphics, String path, int x, int y, int z, int w, int h, float u, float v) {
		if (!path.equals(GUI + "curios/inventory.png")
				|| Minecraft.getInstance().screen == null
				|| !Minecraft.getInstance().screen.getClass().getName().equals("top.theillusivec4.curios.client.gui.CuriosScreen")) {
			return false;
		}
		int sx = Math.round(u * 256);
		int sy = Math.round(v * 256);
		if (sx == 7 && sy == 7 && w == 18 && h % 18 == 0) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, z);
			for (int row = 0; row < h; row += 18) {
				well(g, x, y + row, w, 18, false);
			}
			g.finish();
			return true;
		}
		if (w == 25 && (sx == 91 || sx == 98) && (sy == 0 && h >= 7 || sy == 159 && h == 7)) {
			plate(graphics, x, y, z, w, h, false, false);
			return true;
		}
		if (sx == 32 && sy == 50 && w == 18 && h == 18) {
			plate(graphics, x, y, z, w, h, true, true);
			return true;
		}
		return false;
	}

	public static boolean emiPatch(GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h,
			int u, int v, int border, int center) {
		if (!texture.getNamespace().equals("emi") || !texture.getPath().equals(GUI + "background.png") || w <= 0 || h <= 0) {
			return false;
		}
		if (border == 4 && center == 1 && v == 0 && (u == 0 || u == 9 || u == 18 || u == 27)) {
			plate(graphics, x, y, 0, w, h, u == 27, u == 9);
			return true;
		}
		if (u == 0 && v == 16 && border == 3 && center == 6 && h == 12) {
			// Category and page labels are drawn separately with their native white/hover colors.
			OrbitalGeometry g = new OrbitalGeometry(graphics, 0);
			g.rect(x, y, w, h, DSPStyle.WELL);
			g.rect(x, y + h - .65F, w, .65F, DSPStyle.LINE_SOFT);
			g.finish();
			return true;
		}
		if (border == 5 && center == 1 && v == 0 && (u == 36 || u == 47 || u == 58)) {
			plate(graphics, x, y, 0, w, h, true, u == 58);
			return true;
		}
		return false;
	}

	public static void plate(GuiGraphics graphics, int x, int y, int z, int w, int h, boolean inset, boolean focus) {
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		if (inset) {
			well(g, x, y, w, h, focus);
		} else {
			panel(g, x, y, w, h, focus);
		}
		g.finish();
	}

	private static void panel(OrbitalGeometry g, int x, int y, int w, int h, boolean focus) {
		g.rect(x, y, w, h, DSPStyle.PANEL);
		g.frame(x, y, w, h, focus ? DSPStyle.SIGNAL : DSPStyle.LINE);
		if (w >= 90 && h >= 20) {
			g.rect(x + 9, y + .5F, 17, .75F, DSPStyle.SIGNAL_SOFT);
		}
	}

	private static void well(OrbitalGeometry g, int x, int y, int w, int h, boolean focus) {
		g.rect(x, y, w, h, DSPStyle.INSET);
		g.frame(x, y, w, h, focus ? DSPStyle.AMBER : DSPStyle.LINE);
	}
}
