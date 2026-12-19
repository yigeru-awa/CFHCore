package com.onehumanawa.cfhcore.content.gui.client.artwork;

import java.util.Set;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.content.gui.client.CommandControls;
import com.onehumanawa.cfhcore.content.gui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.gui.client.Projection;

/** Draws DSP chrome at calls that request known stock sprites; content icons keep their native renderer. */
public final class OrbitalArtwork {
	private static final Set<String> PANELS = Set.of("button", "button_highlighted", "button_disabled", "text_field",
		"text_field_highlighted", "tab", "tab_highlighted", "tab_selected", "tab_selected_highlighted", "slot_frame",
		"slider_handle", "slider_handle_highlighted", "scroller", "scroller_background", "checkbox",
		"checkbox_highlighted", "checkbox_selected", "checkbox_selected_highlighted",
		"cross_button", "cross_button_highlighted",
		"page_forward", "page_forward_highlighted", "page_backward", "page_backward_highlighted",
		"locked_button", "locked_button_highlighted", "locked_button_disabled",
		"unlocked_button", "unlocked_button_highlighted", "unlocked_button_disabled");
	private static final Set<String> CONTAINER_PANELS = Set.of(
		"container/beacon/button", "container/beacon/button_selected",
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
	private static final Set<String> BACKDROPS = Set.of(
		"textures/gui/menu_background.png", "textures/gui/menu_list_background.png",
		"textures/gui/inworld_menu_background.png", "textures/gui/inworld_menu_list_background.png");
	private static final Set<String> SEPARATORS = Set.of(
		"textures/gui/header_separator.png", "textures/gui/footer_separator.png",
		"textures/gui/inworld_header_separator.png", "textures/gui/inworld_footer_separator.png");
	private static final Set<String> HUD = Set.of(
		"hotbar", "hotbar_selection", "hotbar_offhand_left", "hotbar_offhand_right",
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
				g.beam(x, y + h / 2F, w, .8F, DSPStyle.LINE);
			} else {
				Projection.panel(g, x, y, w, h);
			}
			g.finish();
			return true;
		}
		return false;
	}

	public static boolean sprite(GuiGraphics graphics, ResourceLocation id, int x, int y, int z,
			int w, int h, boolean cropped) {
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
			g.plate(x + .5F, y, w - 1, h, 5, focused ? 0x7827708E : 0xB30C253F, 0x880B1730);
			if (selected || focused) {
				float rail = name.startsWith("bottom_") ? y + 1 : y + h - 1;
				g.glow(x + w * .5F, rail, w * .5F, h * .55F, 0x6844CBFF);
				g.beam(x, rail, w, 1.3F, DSPStyle.WASH);
			}
		} else if (name.startsWith("slider_handle") || name.startsWith("scroller") && !name.equals("scroller_background")) {
			int tone = disabled ? 0x527DA6BE : focused ? DSPStyle.SIGNAL : 0xB555AAC9;
			g.plate(x + 1, y, Math.max(1, w - 2), h, 4, tone, DSPStyle.fade(tone, .55F));
			g.rect(x + w * .32F, y + h * .5F, w * .36F, .7F, disabled ? DSPStyle.LINE_SOFT : DSPStyle.SIGNAL_SOFT);
		} else if (name.startsWith("cross_button")) {
			g.line(x + 4, y + 4, x + w - 4, y + h - 4, 1.25F, focused ? DSPStyle.SIGNAL : DSPStyle.TEXT);
			g.line(x + w - 4, y + 4, x + 4, y + h - 4, 1.25F, focused ? DSPStyle.SIGNAL : DSPStyle.TEXT);
		} else if (name.equals("slot_frame")) {
			Projection.cell(g, x, y, w, h);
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

	private static void drawAtlasSymbol(GuiGraphics graphics, String name, int x, int y, int z,
			int w, int h, boolean disabled) {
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

	private static void card(OrbitalGeometry g, int x, int y, int w, int h,
			boolean focus, boolean disabled, boolean inset) {
		if (inset || disabled) {
			Projection.field(g, x, y, w, h, focus && !disabled);
		} else if (focus) {
			Projection.selection(g, x, y, w, h, DSPStyle.SIGNAL);
		} else {
			g.plate(x, y, w, h, 4, DSPStyle.PANEL, DSPStyle.INSET);
		}
	}

	private static boolean hud(GuiGraphics graphics, String path, int x, int y, int z, int w, int h) {
		String id = path.substring(4);
		if (!HUD.contains(id)) {
			return false;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, z);
		if (id.equals("hotbar")) {
			g.plate(x, y, w, h, 7, Projection.contrast() ? 0xFF082236 : 0x9D092740, 0xDC071229);
			g.beam(x + 3, y + h - 1, w - 6, 1, DSPStyle.SIGNAL_SOFT);
			float pitch = (w - 2) / 9F;
			for (int i = 0; i < 9; i++) {
				Projection.cell(g, x + 2 + pitch * i, y + 2, pitch - 2, h - 4);
			}
		} else if (id.equals("hotbar_selection")) {
			Projection.selection(g, x + 1, y + 1, w - 2, h - 2, DSPStyle.SIGNAL);
			g.rounded(x + 1, y + 1, w - 2, h - 2, 5, 1F, DSPStyle.SIGNAL, 0, 0);
			g.beam(x + 2, y + 1, w - 4, 1.5F, DSPStyle.TEXT);
		} else if (id.startsWith("experience_bar_") || id.startsWith("jump_bar_")) {
			boolean empty = id.endsWith("background");
			int ink = id.endsWith("cooldown") ? DSPStyle.MUTED : DSPStyle.SIGNAL;
			float cy = y + h * .5F;
			if (empty) {
				g.plate(x, cy - 1.5F, w, 3, 1.5F, DSPStyle.VOID, DSPStyle.INSET);
			} else {
				g.horizontal(x, cy - 1, w, 2, DSPStyle.LILAC, ink);
				float tail = Math.min(6, w);
				g.beam(x + w - tail, cy, tail, 1.5F, DSPStyle.TEXT);
			}
		} else if (id.equals("hotbar_attack_indicator_progress")) {
			g.rect(x + w / 2F - 1, y, 2, h, DSPStyle.SIGNAL);
		} else if (id.equals("hotbar_attack_indicator_background")) {
			g.rect(x + w / 2F - 1, y, 2, h, DSPStyle.VOID);
		} else {
			g.plate(x, y, w, h, 6, DSPStyle.PANEL, DSPStyle.INSET);
			g.beam(x, y + h - 1, w, 1, DSPStyle.SIGNAL_SOFT);
		}
		g.finish();
		return true;
	}
}
