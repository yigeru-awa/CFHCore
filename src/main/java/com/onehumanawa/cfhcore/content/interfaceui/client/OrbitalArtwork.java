package com.onehumanawa.cfhcore.content.interfaceui.client;

import java.util.Set;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Draws DSP chrome at calls that request known stock sprites; content icons keep their native renderer. */
public final class OrbitalArtwork {
	private static final Set<String> PANELS = Set.of("button", "button_highlighted", "button_disabled", "text_field",
		"text_field_highlighted", "tab", "tab_highlighted", "tab_selected", "tab_selected_highlighted", "slot_frame",
		"slider_handle", "slider_handle_highlighted", "scroller", "scroller_background", "checkbox",
		"checkbox_highlighted", "checkbox_selected", "checkbox_selected_highlighted", "cross_button", "cross_button_highlighted",
		"page_forward", "page_forward_highlighted", "page_backward", "page_backward_highlighted",
		"locked_button", "locked_button_highlighted", "locked_button_disabled",
		"unlocked_button", "unlocked_button_highlighted", "unlocked_button_disabled");
	private static final Set<String> CONTAINER_PANELS = Set.of("container/beacon/button", "container/beacon/button_selected",
		"container/beacon/button_disabled", "container/beacon/button_highlighted", "container/anvil/text_field",
		"container/anvil/text_field_disabled", "container/loom/pattern", "container/loom/pattern_highlighted",
		"container/loom/pattern_selected", "container/stonecutter/recipe", "container/stonecutter/recipe_highlighted",
		"container/stonecutter/recipe_selected", "container/villager/scroller", "container/villager/scroller_disabled",
		"container/loom/scroller", "container/loom/scroller_disabled", "container/stonecutter/scroller",
		"container/stonecutter/scroller_disabled", "container/enchanting_table/enchantment_slot",
		"container/enchanting_table/enchantment_slot_highlighted", "container/enchanting_table/enchantment_slot_disabled",
		"container/creative_inventory/scroller", "container/creative_inventory/scroller_disabled",
		"recipe_book/slot_craftable", "recipe_book/slot_many_craftable", "recipe_book/slot_uncraftable",
		"recipe_book/slot_many_uncraftable");
	private static final Set<String> BACKDROPS = Set.of("textures/gui/menu_background.png", "textures/gui/menu_list_background.png",
		"textures/gui/inworld_menu_background.png", "textures/gui/inworld_menu_list_background.png");
	private static final Set<String> SEPARATORS = Set.of("textures/gui/header_separator.png", "textures/gui/footer_separator.png",
		"textures/gui/inworld_header_separator.png", "textures/gui/inworld_footer_separator.png");
	private static final Set<String> HUD = Set.of("hotbar", "hotbar_selection", "hotbar_offhand_left", "hotbar_offhand_right",
		"hotbar_attack_indicator_background", "hotbar_attack_indicator_progress", "experience_bar_background",
		"experience_bar_progress", "jump_bar_background", "jump_bar_cooldown", "jump_bar_progress", "effect_background",
		"effect_background_ambient");

	private OrbitalArtwork() {
	}

	public static boolean background(GuiGraphics graphics, ResourceLocation id, int x, int y, int z, int w, int h,
			float u0, float v0, float u1, float v1) {
		if (!id.getNamespace().equals("minecraft")) {
			return false;
		}
		String path = id.getPath();
		if (BACKDROPS.contains(path)) {
			boolean world = path.contains("inworld");
			boolean list = path.contains("list");
			int top = list ? DSPStyle.INSET : DSPStyle.PANEL;
			graphics.fillGradient(x, y, x + w, y + h, z, world ? (top & 0xFFFFFF) | 0xC2000000 : top,
				world ? (DSPStyle.VOID & 0xFFFFFF) | 0xDC000000 : DSPStyle.VOID);
			return true;
		}
		if (SEPARATORS.contains(path) || path.equals("textures/gui/recipe_book.png")) {
			OrbitalGeometry g = new OrbitalGeometry(graphics, z);
			if (SEPARATORS.contains(path)) {
				g.rect(x, y + h / 2F, w, 0.8F, DSPStyle.LINE);
			} else {
				card(g, x, y, w, h, false, false, false);
				g.rect(x + 7, y + 1, 20, 1, DSPStyle.AMBER);
			}
			g.finish();
			return true;
		}
		return false;
	}

	public static boolean sprite(GuiGraphics graphics, ResourceLocation id, int x, int y, int z, int w, int h, boolean cropped) {
		if (!id.getNamespace().equals("minecraft") || w <= 0 || h <= 0) {
			return false;
		}
		String path = id.getPath();
		if (path.startsWith("hud/")) {
			return hud(graphics, path, x, y, z, w, h);
		}
		if (cropped) {
			return false;
		}
		if (path.startsWith("widget/")) {
			String name = path.substring("widget/".length());
			if (name.equals("slider") || name.equals("slider_highlighted")) {
				OrbitalGeometry g = new OrbitalGeometry(graphics, z);
				g.rect(x, y + h / 2F - 1, w, 2, DSPStyle.LINE_SOFT);
				g.rect(x, y + h / 2F, w, 0.7F, name.endsWith("highlighted") ? DSPStyle.SIGNAL : DSPStyle.LINE);
				g.finish();
				return true;
			}
			if (!PANELS.contains(name)) {
				return false;
			}
			return control(graphics, name, x, y, z, w, h);
		}
		if (CONTAINER_PANELS.contains(path) || isCreativeTab(path)) {
			return control(graphics, path.substring(path.lastIndexOf('/') + 1), x, y, z, w, h);
		}
		if (path.equals("recipe_book/button") || path.equals("recipe_book/button_highlighted")) {
			return control(graphics, path.endsWith("highlighted") ? "book_highlighted" : "book", x, y, z, w, h);
		}
		if (path.startsWith("recipe_book/page_forward") || path.startsWith("recipe_book/page_backward")
				|| path.startsWith("recipe_book/filter_") || path.startsWith("recipe_book/furnace_filter_")
				|| path.equals("recipe_book/tab") || path.equals("recipe_book/tab_selected")) {
			String name = path.substring("recipe_book/".length());
			return control(graphics, name.startsWith("furnace_") ? name.substring("furnace_".length()) : name, x, y, z, w, h);
		}
		return false;
	}

	private static boolean isCreativeTab(String path) {
		if (!path.startsWith("container/creative_inventory/tab_")) {
			return false;
		}
		String tab = path.substring("container/creative_inventory/tab_".length());
		return tab.length() > 1 && tab.charAt(tab.length() - 1) >= '1' && tab.charAt(tab.length() - 1) <= '7'
			&& switch (tab.substring(0, tab.length() - 1)) {
				case "top_selected_", "bottom_selected_", "top_unselected_", "bottom_unselected_" -> true;
				default -> false;
			};
	}

	private static boolean control(GuiGraphics graphics, String name, int x, int y, int z, int w, int h) {
		boolean focused = name.contains("highlighted") || name.endsWith("_selected") || name.contains("_selected_")
			|| name.startsWith("filter_enabled");
		boolean disabled = !name.startsWith("filter_") && (name.endsWith("disabled") || name.endsWith("uncraftable"));
		if (name.startsWith("button") || name.startsWith("page_") || name.startsWith("book") || name.startsWith("filter_")
				|| name.contains("locked_button")) {
			float opacity = RenderSystem.getShaderColor()[3];
			if (opacity > 0) {
				CommandControls.surface(graphics, x, y, z, w, h, !disabled, focused, 1);
				drawAtlasSymbol(graphics, name, x, y, z, w, h, disabled);
			}
			return true;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		boolean selected = name.contains("_selected") && !name.contains("unselected");
		if (name.startsWith("tab") || name.startsWith("top_") || name.startsWith("bottom_")) {
			g.rect(x, y, w, h, focused ? 0x4B7DA6BE : 0x66152732);
			float rail = name.startsWith("bottom_") ? y : y + h - 1;
			g.rect(x + 1, rail, w - 2, selected ? 1.3F : .65F, selected ? DSPStyle.WASH : DSPStyle.LINE_SOFT);
		} else if (name.startsWith("slider_handle") || name.startsWith("scroller") && !name.equals("scroller_background")) {
			g.rect(x + 1, y, Math.max(1, w - 2), h, disabled ? 0x527DA6BE : focused ? DSPStyle.CONTROL_OVER : DSPStyle.CONTROL);
			g.rect(x + w * .32F, y + h * .5F, w * .36F, .7F, disabled ? DSPStyle.LINE_SOFT : DSPStyle.SIGNAL_SOFT);
		} else if (name.startsWith("cross_button")) {
			g.line(x + 4, y + 4, x + w - 4, y + h - 4, 1.25F, focused ? DSPStyle.SIGNAL : DSPStyle.TEXT);
			g.line(x + w - 4, y + 4, x + 4, y + h - 4, 1.25F, focused ? DSPStyle.SIGNAL : DSPStyle.TEXT);
		} else if (name.equals("slot_frame")) {
			g.frame(x, y, w, h, DSPStyle.LINE);
		} else {
			boolean inset = name.startsWith("text_field") || name.startsWith("checkbox") || name.equals("scroller_background");
			card(g, x, y, w, h, focused, disabled, inset);
			if (name.startsWith("checkbox_selected")) {
				g.line(x + w * 0.24F, y + h * 0.52F, x + w * 0.43F, y + h * 0.70F, 1.4F, DSPStyle.SIGNAL);
				g.line(x + w * 0.43F, y + h * 0.70F, x + w * 0.77F, y + h * 0.31F, 1.4F, DSPStyle.SIGNAL);
			}
		}
		g.finish();
		return true;
	}

	private static void drawAtlasSymbol(GuiGraphics graphics, String name, int x, int y, int z, int w, int h, boolean disabled) {
		if (w < 7 || h < 7 || name.startsWith("button")) {
			return;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		float cx = x + w / 2F;
		float cy = y + h / 2F;
		float r = Math.min(w, h) * .22F;
		int color = disabled ? DSPStyle.MUTED : DSPStyle.SIGNAL;
		if (name.startsWith("page_")) {
			CommandControls.chevron(g, cx, cy, r * 1.6F, r * 2, name.startsWith("page_forward"), color);
		} else if (name.startsWith("filter_")) {
			int filterColor = name.startsWith("filter_enabled") ? DSPStyle.AMBER : DSPStyle.MUTED;
			g.line(cx - r, cy - r, cx + r, cy - r, 1, filterColor);
			g.line(cx - r, cy - r, cx - .4F, cy + .25F, 1, filterColor);
			g.line(cx + r, cy - r, cx + .4F, cy + .25F, 1, filterColor);
			g.line(cx, cy, cx, cy + r, 1, filterColor);
		} else if (name.startsWith("book")) {
			g.line(cx - r * 1.2F, cy - r, cx, cy - r * .65F, 1, color);
			g.line(cx, cy - r * .65F, cx + r * 1.2F, cy - r, 1, color);
			g.line(cx - r * 1.2F, cy + r * .65F, cx, cy + r, 1, color);
			g.line(cx, cy + r, cx + r * 1.2F, cy + r * .65F, 1, color);
			g.rect(cx - r * 1.2F, cy - r, 1, r * 1.65F, color);
			g.rect(cx - .5F, cy - r * .65F, 1, r * 1.65F, color);
			g.rect(cx + r * 1.2F - 1, cy - r, 1, r * 1.65F, color);
		} else {
			boolean locked = name.startsWith("locked_button");
			g.frame(cx - r, cy - .4F, r * 2, r + 1.3F, color);
			float side = r * .64F;
			float top = cy - r * 1.24F;
			g.line(cx - side, cy, cx - side, top + 1, 1, color);
			g.line(cx - side, top + 1, cx - side + 1, top, 1, color);
			g.line(cx - side + 1, top, cx + side - 1, top, 1, color);
			g.line(cx + side - 1, top, cx + side, top + 1, 1, color);
			g.line(cx + side, top + 1, cx + side, locked ? cy : cy - r * .64F, 1, color);
		}
		g.finish();
	}

	private static void card(OrbitalGeometry g, int x, int y, int w, int h, boolean focus, boolean disabled, boolean inset) {
		int fill = inset || disabled ? DSPStyle.INSET : DSPStyle.PANEL;
		g.rect(x, y, w, h, fill);
		g.frame(x, y, w, h, focus ? DSPStyle.SIGNAL : DSPStyle.LINE);
	}

	private static boolean hud(GuiGraphics graphics, String path, int x, int y, int z, int w, int h) {
		String id = path.substring(4);
		if (!HUD.contains(id)) {
			return false;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		if (id.equals("hotbar")) {
			g.instrument(x, y, w, h, 3F, .8F, DSPStyle.LINE, DSPStyle.PANEL, 0xF007101D);
			float pitch = (w - 2) / 9F;
			for (int i = 0; i < 9; i++) {
				float left = x + 1 + pitch * i;
				g.gradient(left + 1, y + 2, pitch - 2, h - 4, 0x1C8DEBFF, 0x038DEBFF);
				g.rect(left + pitch * .39F, y + h - 2, pitch * .22F, 1, DSPStyle.LINE);
			}
		} else if (id.equals("hotbar_selection")) {
			g.instrument(x + 1, y + 1, w - 2, h - 2, 3, 1, DSPStyle.SIGNAL, 0x448DEBFF, 0x108DEBFF);
			g.rect(x + 5, y + 1, w - 10, 1.6F, DSPStyle.BAR);
			g.rect(x + w / 2F - 3, y + h - 3, 6, 1.6F, DSPStyle.BAR);
		} else if (id.startsWith("experience_bar_") || id.startsWith("jump_bar_")) {
			boolean empty = id.endsWith("background");
			int color = empty ? DSPStyle.VOID : id.endsWith("cooldown") ? DSPStyle.MUTED : DSPStyle.SIGNAL;
			g.rect(x, y + 1, w, Math.max(1, h - 2), color);
			for (int i = 10; i < w; i += 10) {
				g.rect(x + i, y + 1, .75F, Math.max(1, h - 2), empty ? DSPStyle.LINE : DSPStyle.INSET);
			}
		} else if (id.equals("hotbar_attack_indicator_progress")) {
			g.rect(x + w / 2F - 1, y, 2, h, DSPStyle.SIGNAL);
		} else if (id.equals("hotbar_attack_indicator_background")) {
			g.rect(x + w / 2F - 1, y, 2, h, DSPStyle.VOID);
		} else {
			g.instrument(x, y, w, h, 2F, .8F, DSPStyle.LINE, DSPStyle.PANEL, DSPStyle.INSET);
		}
		g.finish();
		return true;
	}
}
