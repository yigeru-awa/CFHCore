package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.client.gui.GuiGraphics;

/** JEI supplies scalable nine-slices as well as individual icons from its GUI atlas. */
final class JeiRecipeArtwork {
	private JeiRecipeArtwork() {
	}

	static boolean draw(GuiGraphics graphics, String id, int x, int y, int z, int w, int h) {
		RecipeGlyph icon = switch (id) {
			case "icons/arrow_next_v2" -> RecipeGlyph.NEXT;
			case "icons/arrow_previous_v2" -> RecipeGlyph.PREVIOUS;
			case "icons/recipe_transfer", "recipe_plus_sign" -> RecipeGlyph.ADD;
			case "icons/recipe_bookmark", "icons/bookmark_button_enabled", "icons/bookmark_button_disabled" ->
				RecipeGlyph.BOOKMARK;
			case "icons/config_button" -> RecipeGlyph.SETTINGS;
			default -> null;
		};
		if (icon != null) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, z);
			int ink = id.endsWith("disabled") ? DSPStyle.MUTED : DSPStyle.SIGNAL;
			icon.draw(g, x + w * .5F, y + h * .5F, Math.min(w, h) * .41F, ink);
			g.finish();
			return true;
		}

		OrbitalGeometry g;
		switch (id) {
			case "gui_background_v2", "ingredient_list_background_v2", "bookmark_list_background_v2",
					"interactive_ingredient_tooltip_background", "completion_overlay_background" -> {
				g = new OrbitalGeometry(graphics, z);
				RecipeChrome.window(g, x, y, w, h);
			}
			case "single_recipe_background_v2", "recipe_preview_background_v2" -> {
				g = new OrbitalGeometry(graphics, z);
				RecipeChrome.recipe(g, x, y, w, h);
			}
			case "slot", "output_slot", "recipe_catalyst_slot_background_v2" -> {
				g = new OrbitalGeometry(graphics, z);
				RecipeChrome.Slot slot = switch (id) {
					case "output_slot" -> RecipeChrome.Slot.OUTPUT;
					case "recipe_catalyst_slot_background_v2" -> RecipeChrome.Slot.CATALYST;
					default -> RecipeChrome.Slot.INPUT;
				};
				RecipeChrome.slot(g, x, y, w, h, slot);
			}
			case "ingredient_list_slot_background_v2", "bookmark_list_slot_background_v2" -> {
				// Item grids can have hundreds of cells. Avoid a full instrument mesh for each one.
				g = new OrbitalGeometry(graphics, z);
				g.gradient(x + .5F, y + .5F, w - 1, h - 1, 0x88305B74, 0x66061423);
			}
			case "tab_selected", "tab_unselected" -> {
				g = new OrbitalGeometry(graphics, z);
				RecipeChrome.tab(g, x, y, w, h, id.equals("tab_selected"));
			}
			case "catalyst_tab_v2", "recipe_options_tab_v2" -> {
				g = new OrbitalGeometry(graphics, z);
				RecipeChrome.dock(g, x, y, w, h);
			}
			case "button_enabled_v2", "button_highlight_v2", "button_disabled_v2", "button_pressed_v2",
					"button_pressed_highlight_v2" -> {
				g = new OrbitalGeometry(graphics, z);
				RecipeChrome.button(g, x, y, w, h, !id.contains("disabled"), id.contains("highlight"), id.contains("pressed"));
			}
			case "scrollbar_background_v2", "search_background_v2" -> {
				g = new OrbitalGeometry(graphics, z);
				RecipeChrome.rail(g, x, y, w, h);
				if (id.equals("search_background_v2") && w > 20) {
					g.rect(x + 2, y + 3, 1, h - 6, DSPStyle.SIGNAL);
				}
			}
			case "scrollbar_marker_v2" -> {
				g = new OrbitalGeometry(graphics, z);
				g.instrument(x, y, w, h, 1.5F, .7F, DSPStyle.SIGNAL, 0xFF438EAF, 0xFF225175);
			}
			default -> {
				return false;
			}
		}
		g.finish();
		return true;
	}
}
