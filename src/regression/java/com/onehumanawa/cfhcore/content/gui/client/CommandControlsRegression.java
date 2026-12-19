package com.onehumanawa.cfhcore.content.gui.client;

import java.util.ArrayList;

import net.minecraft.network.chat.Component;

import com.onehumanawa.cfhcore.content.gui.client.CommandControls.Role;
import com.onehumanawa.cfhcore.content.gui.client.CommandControls.State;
import com.onehumanawa.cfhcore.content.gui.client.artwork.RecipeArtworkRegression;
import com.onehumanawa.cfhcore.content.gui.client.inventory.StorageGlass;
import com.onehumanawa.cfhcore.content.gui.client.menu.DSPCanvasScaler;
import com.onehumanawa.cfhcore.content.gui.client.menu.DSPLoadWindow;
import com.onehumanawa.cfhcore.content.gui.client.menu.DSPMainMenu;
import com.onehumanawa.cfhcore.content.gui.client.menu.WorldTransitionArtwork;

/** Headless contracts for menu transitions and for native hit targets in the reference compositions. */
public final class CommandControlsRegression {
	private CommandControlsRegression() {
	}

	public static void main(String[] args) {
		interaction();
		layout();
		geometry();
		RecipeArtworkRegression.verify();
		System.out.println("PASS: menu interaction, native layout, panel geometry and recipe crops");
	}

	private static void geometry() {
		record Vertex(float x, float y, int color) {}
		var vertices = new ArrayList<Vertex>();
		var mesh = new OrbitalMesh(.5F) {
			@Override
			void vertex(float x, float y, int color) {
				vertices.add(new Vertex(x, y, color));
			}
		};
		int edge = 0xFF80C0FF;
		mesh.rounded(10, 12, 80, 24, 6, 1, edge, 0xFF000000, 0xFFFFFFFF);
		require(vertices.size() == 36 * 12, "rounded plate must include fringe, border and fill");
		require(vertices.getFirst().equals(vertices.get(vertices.size() - 11)), "open fringe");
		require(vertices.get(3).equals(new Vertex(16, 12, edge)), "upper edge drifted");
		require(vertices.get(8).equals(new Vertex(50, 24, 0xFF808080)), "gradient center changed");
		for (int radius : new int[] {48, 49}) {
			vertices.clear();
			mesh.glow(12, 14, radius, 3, edge);
			require(vertices.size() == (radius == 48 ? 16 : 32) * 4, "wrong glow detail");
			require(vertices.get(1).equals(new Vertex(12 + radius, 14, edge & 0xFFFFFF))
				&& vertices.get(1).equals(vertices.getLast()), "glow perimeter changed");
		}
		vertices.clear();
		mesh.rounded(0, 0, 0, 16, 2, 1, edge, edge, edge);
		mesh.glow(0, 0, 16, 16, 0);
		require(vertices.isEmpty(), "invisible controls must not emit vertices");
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
		require(motion.bar() == 0 && motion.wash() == 0 && motion.type() == .6F, "idle action has selection feedback");
		motion.frame(100, true, false, false);
		require(motion.bar() > motion.wash() && motion.wash() > .6F && motion.bar() < 1,
			"selection snapped or channels inverted");
		require(motion.type() > .629F && motion.type() < .63F, "label did not ease toward the hover size");
		motion.frame(200, true, true, false);
		require(motion.type() > .6F && motion.type() < .601F, "press did not compress the hovered label");
		motion.frame(240, true, false, true);
		require(motion.bar() == 1 && motion.wash() == 1 && motion.type() == .63F, "reduced-motion selection endpoint");
		motion.frame(250, false, false, true);
		require(motion.bar() == 0 && motion.wash() == 0 && motion.type() == .6F, "stale highlight after focus left");
		require(DSPButton.glass(true, false, 0) == DSPStyle.CONTROL
			&& DSPButton.glass(true, false, 1) == DSPStyle.CONTROL_OVER
			&& DSPButton.glass(true, true, 1) == DSPStyle.CONTROL_DOWN, "button states must match the glass palette");
		require((DSPStyle.CONTROL >>> 24) < (DSPStyle.CONTROL_DOWN >>> 24)
			&& (DSPStyle.CONTROL_DOWN >>> 24) < (DSPStyle.CONTROL_OVER >>> 24), "press and hover must stay distinct");
	}

	private static void layout() {
		require(role("menu.returnToGame") == Role.LEAD && role("menu.quit") == Role.EXIT, "action priority lost");
		require(role("gui.back") == Role.BACK && role("gui.cancel") == Role.BACK, "back direction lost");
		require(role("menu.disconnect") == Role.DEPARTURE && role("fml.menu.mods") == Role.BADGE, "overlay role lost");
		require(CommandControls.rightInset(Role.DEPARTURE, 50) >= 18 && CommandControls.rightInset(Role.BADGE, 50) >= 15,
			"label overlaps a reporting or status icon");
		require(CommandControls.role(Component.literal("Unknown"), true, false) == Role.CYCLE, "cycle marker lost");
		require(CommandControls.role(Component.literal("Unknown"), false, true) == Role.ICON,
			"icon must not have a text label");
		DSPCanvasScaler canvas = DSPCanvasScaler.of(960, 540, 1080);
		DSPMainMenu.Layout wide = DSPMainMenu.Layout.fit(canvas, false);
		require(wide != null && wide.logoX() == 59 && wide.logoY() == 31 && wide.left() == 71 && wide.top() == 162
			&& wide.pitch() == 36 && wide.rowHeight() == 29, "1080p reference masthead or menu column drifted");
		require(wide.logoX() * 2 + wide.logoWidth() == wide.left() * 2 + wide.width()
			&& wide.top() - wide.logoY() - Math.round(wide.logoWidth() * .31F) >= 14,
			"the title must land centered over the action column with room for the console heading");
		DSPMainMenu.Layout small = DSPMainMenu.Layout.fit(DSPCanvasScaler.of(320, 240, 720), false);
		require(small != null && small.row(0).bottom() <= small.row(1).y() && small.row(6).bottom() <= 222,
			"compact action targets overlap or cover the footer");
		DSPLoadWindow.Layout split = DSPLoadWindow.Layout.fit(canvas, false);
		require(split != null && split.details() != null && split.listBox().width() >= 305 + 32
			&& split.listBox().right() < split.details().x() && split.details().bottom() < split.footerY(),
				"server inspector covers native controls");
		DSPLoadWindow.Layout compact = DSPLoadWindow.Layout.fit(DSPCanvasScaler.of(320, 240, 720), true);
		require(compact != null && compact.details() == null && compact.footerY() + 2 * compact.buttonHeight() + 3 <= 240,
			"compact load window did not reflow its controls");
		for (int top : new int[]{52, 63, 65, 66, 90}) {
			int y = StorageGlass.creativeShortcutY(top);
			int team = StorageGlass.creativeShortcutX(0, top, 195, true);
			int quests = StorageGlass.creativeShortcutX(0, top, 195, false);
			require(y >= 0 && (y + 16 <= top - 50 || team >= 20 && team + StorageGlass.SHORTCUT_WIDTH <= 77
				&& quests >= 118 && quests + StorageGlass.SHORTCUT_WIDTH <= 175), "Creative paging overlap");
		}
		for (int left : new int[]{40, 117}) {
			int team = StorageGlass.shortcutX(left, true);
			int quests = StorageGlass.shortcutX(left, false);
			require(team >= left && team + StorageGlass.SHORTCUT_WIDTH < quests
				&& quests + StorageGlass.SHORTCUT_WIDTH < left + StorageGlass.TITLE_OFFSET
				&& StorageGlass.inHeader(left, 50, 176, quests + StorageGlass.SHORTCUT_WIDTH - 1, 49),
				"Inventory shortcuts must move with the header and clear the title");
		}
		require(StorageGlass.inHeader(40, 50, 176, 40, 34) && StorageGlass.inHeader(40, 50, 176, 215.9, 49.9)
			&& !StorageGlass.inHeader(40, 50, 176, 216, 40) && !StorageGlass.inHeader(40, 50, 176, 48, 33.9)
			&& !StorageGlass.inHeader(40, 12, 176, 48, 11), "drop protection must match the visible inventory header");
		WorldTransitionArtwork.Frame stage = WorldTransitionArtwork.Frame.fit(320, 180);
		require(stage != null && stage.labelY() > 90 && stage.barY() < 180 && stage.labelX() + stage.labelWidth() < 320,
			"loading rail must fit below the horizon at compact GUI scales");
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
