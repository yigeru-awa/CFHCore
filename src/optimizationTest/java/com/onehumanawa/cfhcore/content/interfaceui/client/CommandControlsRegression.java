package com.onehumanawa.cfhcore.content.interfaceui.client;

import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.interfaceui.client.CommandControls.Role;
import com.onehumanawa.cfhcore.content.interfaceui.client.CommandControls.State;
import com.onehumanawa.cfhcore.content.interfaceui.client.inventory.StorageGlass;

/** Headless contracts for menu transitions and for native hit targets in the reference compositions. */
public final class CommandControlsRegression {
	private CommandControlsRegression() {
	}

	public static void main(String[] args) {
		interaction();
		layout();
		System.out.println("PASS: menu interaction and responsive native layout (2 cases)");
	}

	private static void interaction() {
		require(CommandControls.state(true, false, false, false) == State.IDLE, "idle state lost");
		require(CommandControls.state(true, true, false, false) == State.HOVER, "pointer hover lost");
		require(CommandControls.state(true, false, true, false) == State.FOCUS, "keyboard-only focus lost");
		require(CommandControls.state(true, true, true, true) == State.ENGAGED, "press state lost");
		require(CommandControls.state(false, true, true, true) == State.DISABLED, "disabled must win over other states");
		require(CommandControls.state(true, true, false, true) == State.HOVER, "press elsewhere engaged this control");
		require(CommandControls.backing(true, State.IDLE) == 0 && CommandControls.backing(true, State.DISABLED) == 0,
			"the unselected Create goggles must have no backing");
		int hoverAlpha = CommandControls.backing(true, State.HOVER) >>> 24;
		require(hoverAlpha > 0 && hoverAlpha < 40 && (CommandControls.backing(true, State.ENGAGED) >>> 24) > hoverAlpha,
			"an icon needs subtle, distinct hover and press feedback");
		require(CommandControls.backing(false, State.IDLE) == DSPStyle.CONTROL, "ordinary buttons lost their glass surface");
		DSPMainMenuButton motion = new DSPMainMenuButton();
		motion.frame(0, false, false, false);
		require(motion.barX() == -20 && motion.barHeight() == 30 && motion.wash() == 0, "idle title must be bare text");
		motion.frame(100, true, false, false);
		require(motion.bar() > motion.wash() && motion.wash() > .6F && motion.bar() < 1, "selection snapped or channels inverted");
		require(motion.type() > .69F && motion.type() < .7F, "label did not expand on hover");
		motion.frame(200, true, true, false);
		require(motion.type() > .65F && motion.type() < .66F, "press did not compress the hovered label");
		motion.frame(240, true, false, true);
		require(motion.barX() == -3 && motion.barHeight() == 46 && motion.type() == .7F, "reduced-motion selection endpoint");
		motion.frame(250, false, false, true);
		require(motion.bar() == 0 && motion.wash() == 0 && motion.type() == .6F, "stale highlight after focus left");
		require(DSPButton.glass(true, false, 0) == 0x777DA6BE && DSPButton.glass(true, false, 1) == 0xB97DA6BE
			&& DSPButton.glass(true, true, 1) == 0x8B7DA6BE, "window control material opacities drifted");
	}

	private static void layout() {
		require(role("menu.returnToGame") == Role.LEAD && role("menu.quit") == Role.EXIT, "action priority lost");
		require(role("gui.back") == Role.BACK && role("gui.cancel") == Role.BACK, "back direction lost");
		require(role("menu.disconnect") == Role.DEPARTURE && role("fml.menu.mods") == Role.BADGE, "overlay role lost");
		require(CommandControls.rightInset(Role.DEPARTURE, 50) >= 18 && CommandControls.rightInset(Role.BADGE, 50) >= 15,
			"label overlaps a reporting or status icon");
		require(CommandControls.role(Component.literal("Unknown"), true, false) == Role.CYCLE, "cycle marker lost");
		require(CommandControls.role(Component.literal("Unknown"), false, true) == Role.ICON, "icon must not have a text label");
		DSPCanvasScaler canvas = DSPCanvasScaler.of(960, 540, 1080);
		DSPMainMenu.Layout wide = DSPMainMenu.Layout.fit(canvas, 8);
		require(wide != null && wide.logoX() == 50 && wide.logoY() == 30 && wide.left() == 88 && wide.top() == 155
			&& wide.pitch() == 30 && wide.rowHeight() == 25, "1080p reference masthead or menu column drifted");
		DSPMainMenu.Layout small = DSPMainMenu.Layout.fit(DSPCanvasScaler.of(320, 240, 720), 8);
		require(small != null && small.row(0).bottom() <= small.row(1).y() && small.row(7).bottom() <= 222,
			"compact action targets overlap or cover the footer");
		DSPLoadWindow.Layout split = DSPLoadWindow.Layout.fit(canvas, false);
		require(split != null && split.details() != null && split.listBox().width() >= 305 + 32
			&& split.listBox().right() < split.details().x() && split.details().bottom() < split.footerY(), "server inspector covers native controls");
		DSPLoadWindow.Layout compact = DSPLoadWindow.Layout.fit(DSPCanvasScaler.of(320, 240, 720), true);
		require(compact != null && compact.details() == null && compact.footerY() + 2 * compact.buttonHeight() + 3 <= 240,
			"compact load window did not reflow its controls");
		require(StorageGlass.inHeader(40, 50, 176, 40, 34) && StorageGlass.inHeader(40, 50, 176, 215.9, 49.9)
			&& !StorageGlass.inHeader(40, 50, 176, 216, 40) && !StorageGlass.inHeader(40, 50, 176, 48, 33.9)
			&& !StorageGlass.inHeader(40, 12, 176, 48, 11), "drop protection must match the visible inventory header");
		WorldTransitionArtwork.Frame stage = WorldTransitionArtwork.Frame.fit(320, 180);
		require(stage != null && stage.labelY() > 90 && stage.barY() < 180 && stage.labelX() + stage.labelWidth() < 320,
			"loading rail must fit below the horizon at compact GUI scales");
		String pot = "textures/gui/jei/cooking_pot.png";
		String board = "textures/gui/jei/cutting_board.png";
		require(crop(pot, 0, 0, 116, 56) == CookingRecipeArtwork.Slice.POT && crop(pot, 0, 0, 22, 72) == null
			&& crop(board, 4, 7, 107, 44) == CookingRecipeArtwork.Slice.BOARD_COMPACT
			&& crop(board, 0, 0, 117, 57) == CookingRecipeArtwork.Slice.BOARD
			&& crop(board, 18, 58, 18, 18) == CookingRecipeArtwork.Slice.CHANCE
			&& crop("textures/gui/cooking_pot.png", 176, 15, 1, 17) == CookingRecipeArtwork.Slice.FLOW
			&& crop("textures/gui/other.png", 0, 0, 116, 56) == null, "recipe crops must match both the viewer and the atlas");
		String grindstone = "textures/gui/container/grindstone.png";
		String brewing = "textures/gui/container/brewing_stand.png";
		require(vanillaCrop(grindstone, 30, 15, 116, 56) != 0 && vanillaCrop(grindstone, 0, 0, 176, 166) == 0
			&& vanillaCrop(brewing, 16, 14, 103, 61) != 0 && vanillaCrop(brewing, 176, 0, 9, 1) != 0
			&& vanillaCrop(brewing, 185, 28, 12, 1) != 0 && vanillaCrop(brewing, 185, 28, 12, 2) == 0
			&& VanillaRecipeArtwork.vanillaPart(brewing, 103, 61, 16, 14, 16 / 256F, 14 / 256F, 1F, 1F) == 0,
			"vanilla recipe backgrounds and clipped progress must match without replacing a whole container or a scaled draw");
	}

	private static int vanillaCrop(String path, int u, int v, int w, int h) {
		return VanillaRecipeArtwork.vanillaPart(path, w, h, u, v, u / 256F, v / 256F, (u + w) / 256F, (v + h) / 256F);
	}

	private static CookingRecipeArtwork.Slice crop(String path, int u, int v, int w, int h) {
		return CookingRecipeArtwork.slice(path, w, h, u / 256F, v / 256F, (u + w) / 256F, (v + h) / 256F);
	}

	private static Role role(String key) {
		return CommandControls.role(Component.translatable(key), false, false);
	}

	private static void require(boolean satisfied, String message) {
		if (!satisfied) {
			throw new AssertionError(message);
		}
	}
}
