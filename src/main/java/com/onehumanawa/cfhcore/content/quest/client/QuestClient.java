package com.onehumanawa.cfhcore.content.quest.client;

import java.util.Set;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.interfaceui.client.DSPButton;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;
import com.onehumanawa.cfhcore.content.interfaceui.client.Projection;
import com.onehumanawa.cfhcore.content.interfaceui.client.inventory.StorageGlass;
import com.onehumanawa.cfhcore.content.quest.QuestBook;
import com.onehumanawa.cfhcore.content.quest.QuestLedger.View;
import com.onehumanawa.cfhcore.net.QuestNetwork;

/** Client projection only. All progress and editing decisions are made by the server. */
public final class QuestClient {
	private static final KeyMapping OPEN = new KeyMapping("cfhcore.quests.title", GLFW.GLFW_KEY_J, "key.categories.inventory");
	static QuestBook book;
	static View view;
	static String revision;
	static Set<String> done = Set.of();
	private static boolean rewards;

	private QuestClient() {}

	public static void init(IEventBus bus) {
		QuestNetwork.receive(QuestClient::receive);
		bus.addListener(QuestClient::keys);
		NeoForge.EVENT_BUS.addListener(QuestClient::tick);
		NeoForge.EVENT_BUS.addListener(QuestClient::clear);
		NeoForge.EVENT_BUS.addListener(QuestClient::hud);
		NeoForge.EVENT_BUS.addListener(QuestClient::inventory);
	}

	/** Place both controls above the slots, clearing the tabs in creative mode. */
	private static void inventory(ScreenEvent.Init.Post event) {
		if (event.getScreen() instanceof AbstractContainerScreen<?> screen
				&& (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen)) {
			event.addListener(new InventoryShortcut(screen, true));
			event.addListener(new InventoryShortcut(screen, false));
		}
	}

	private static final class InventoryShortcut extends Button {
		private final AbstractContainerScreen<?> screen;
		private final boolean team;

		InventoryShortcut(AbstractContainerScreen<?> screen, boolean team) {
			super(0, 0, StorageGlass.SHORTCUT_WIDTH, 16, QuestPage.t(team ? "shortcut.team" : "shortcut.quests"),
				button -> {
					if (available() && screen.getMenu().getCarried().isEmpty()) {
						Minecraft.getInstance().setScreen(team ? new TeamScreen(screen) : new QuestScreen(screen));
					}
				}, DEFAULT_NARRATION);
			this.screen = screen;
			this.team = team;
			setTooltip(Tooltip.create(QuestPage.t(team ? "team" : "journal")));
			position();
		}

		private void position() {
			if (screen instanceof CreativeModeInventoryScreen) {
				setX(StorageGlass.creativeShortcutX(screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), team));
				setY(StorageGlass.creativeShortcutY(screen.getGuiTop()));
			} else {
				setX(StorageGlass.shortcutX(screen.getGuiLeft(), team));
				setY(Math.max(0, screen.getGuiTop() - 16));
			}
			active = available() && screen.getMenu().getCarried().isEmpty();
		}

		@Override
		protected void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
			position();
			int x = getX(), y = getY();
			boolean hot = active && isHoveredOrFocused();
			int ink = !active ? QuestArt.LOCKED : hot ? QuestArt.WHITE : QuestArt.ACCENT;
			var mesh = OrbitalGeometry.widget(g, 0);
			mesh.rounded(x, y + 1, width, 14, 3, 1, hot ? ink : QuestArt.BORDER,
				hot ? QuestArt.FACE : QuestArt.FACE_DEEP, QuestArt.BAR);
			if (team) {
				QuestArt.symbol(mesh, QuestArt.Mark.TEAM, x + 9, y + 8, ink);
			}
			mesh.finish();
			if (!team) {
				g.pose().pushPose();
				g.pose().translate(x + 3, y + 2, 0);
				g.pose().scale(.75F, .75F, 1);
				g.renderItem(QuestPage.icon("minecraft:book"), 0, 0);
				g.pose().popPose();
			}
			DSPButton.label(g, Minecraft.getInstance().font, getMessage(), x + 17, y + 8, width - 19, .9F, ink, true);
			if (available() && (team ? !view.invitations().isEmpty() : rewards)) {
				var badge = OrbitalGeometry.widget(g, 180);
				QuestArt.alert(badge, x + width - 2, y + 3);
				badge.finish();
			}
		}
	}

	private static void keys(RegisterKeyMappingsEvent event) {
		event.register(OPEN);
	}

	private static void clear(ClientPlayerNetworkEvent.LoggingOut event) {
		book = null;
		view = null;
		revision = null;
		rewards = false;
		done = Set.of();
	}

	public static boolean available() {
		return view != null;
	}

	public static void open() {
		Minecraft mc = Minecraft.getInstance();
		if (available()) {
			mc.setScreen(new QuestScreen(null));
		} else if (mc.player != null) {
			mc.player.displayClientMessage(QuestPage.t("error.channel"), true);
		}
	}

	private static void tick(ClientTickEvent.Post event) {
		while (OPEN.consumeClick()) {
			if (Minecraft.getInstance().screen == null) {
				open();
			}
		}
	}

	static void send(String action, String id, String value) {
		QuestNetwork.request(new QuestNetwork.Request(action, id, value, view.scope(), revision));
	}

	private static void receive(QuestNetwork.Sync packet) {
		Minecraft mc = Minecraft.getInstance();
		boolean refresh = !packet.revision().equals(revision);
		if (refresh && packet.book().isEmpty()) {
			return;
		}
		View before = view;
		Set<String> previous = done;
		try {
			var next = refresh ? QuestBook.parse(packet.book()) : book;
			var snapshot = QuestBook.JSON.fromJson(packet.view(), View.class);
			done = next.completed(snapshot.progress());
			book = next;
			view = snapshot;
			rewards = next.quests().stream().anyMatch(QuestScreen::ready);
			revision = packet.revision();
		} catch (RuntimeException e) {
			CFHCore.LOGGER.warn("Cannot read quest snapshot", e);
			return;
		}
		if (mc.screen instanceof QuestPage page) {
			page.update(packet.action(), packet.message(), refresh);
		}
		switch (packet.action()) {
			case "quests" -> open();
			case "team" -> mc.setScreen(new TeamScreen(null));
			case "invited" -> {
				if (mc.player != null) {
					mc.player.sendSystemMessage(QuestPage.t("invitation", OPEN.getTranslatedKeyMessage()));
				}
			}
			default -> {
				if (mc.screen == null && mc.player != null && !refresh && before != null && before.scope().equals(view.scope())) {
					done.stream().filter(id -> !previous.contains(id)).findFirst().ifPresent(id ->
						mc.player.displayClientMessage(QuestPage.t("completed", QuestPage.label(book.get(id).title())), true));
				}
			}
		}
	}

	private static void hud(RenderGuiEvent.Post event) {
		var mc = Minecraft.getInstance();
		if (mc.player == null || mc.screen != null || mc.options.hideGui || view == null
				|| mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		var quest = book.get(view.pin());
		if (quest == null) {
			return;
		}
		var g = event.getGuiGraphics();
		int w = Math.min(166, g.guiWidth() / 2);
		int color = QuestScreen.color(quest);
		int x = 5, y = 5;
		var mesh = OrbitalGeometry.widget(g, 0);
		Projection.panel(mesh, x, y, w, 31);
		float progress = (float) quest.fraction(view.progress());
		mesh.horizontal(x + 5, y + 27, (w - 10) * progress, 1.5F, QuestArt.ACCENT, QuestArt.CHECK);
		mesh.finish();
		g.renderItem(QuestPage.icon(quest.icon()), x + 5, y + 6);
		var title = QuestPage.label(quest.title());
		Component detail = QuestPage.t(QuestScreen.status(quest));
		if (!QuestScreen.done(quest) && QuestScreen.open(quest)) {
			for (var goal : quest.goals()) {
				int n = goal.value(quest.id(), view.progress());
				if (n < goal.count()) {
					var name = goal.target().isEmpty() ? QuestPage.t(QuestPage.kind(goal.type())) : QuestPage.target(goal);
					detail = Component.literal(n + "/" + goal.count() + "  ").append(name);
					break;
				}
			}
		}
		g.drawString(mc.font, mc.font.plainSubstrByWidth(title.getString(), w - 29), x + 25, y + 5, color, true);
		g.drawString(mc.font, mc.font.plainSubstrByWidth(detail.getString(), w - 29), x + 25, y + 16, QuestArt.WHITE, true);
	}
}
