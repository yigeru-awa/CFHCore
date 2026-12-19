package com.onehumanawa.cfhcore.content.ultimine.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import com.onehumanawa.cfhcore.content.ultimine.MiningShape;
import com.onehumanawa.cfhcore.content.ultimine.Ultimine;
import com.onehumanawa.cfhcore.net.UltimineNetwork;

/** Local estimates never authorize a block break. */
public final class UltimineClient {
	private static final String PREFIX = "cfhcore.ultimine.";
	private static final KeyMapping HOLD = new KeyMapping(PREFIX + "hold", GLFW.GLFW_KEY_GRAVE_ACCENT, "key.categories.gameplay");
	private static final KeyMapping NEXT = new KeyMapping(PREFIX + "next", GLFW.GLFW_KEY_UP, "key.categories.gameplay");
	private static final KeyMapping PREV = new KeyMapping(PREFIX + "previous", GLFW.GLFW_KEY_DOWN, "key.categories.gameplay");
	private static final MiningShape[] SHAPES = MiningShape.values();
	private static final List<BlockPos> PREVIEW = new ArrayList<>();
	private static List<BlockPos> outlined = List.of();
	private static List<SelectionOutline.Edge> outline = List.of();
	private static int mode, heartbeat;
	private static double scroll;
	private static int sent = -1;

	private UltimineClient() {}

	public static void register(IEventBus bus) {
		bus.addListener(UltimineClient::keys);
		NeoForge.EVENT_BUS.addListener(UltimineClient::tick);
		NeoForge.EVENT_BUS.addListener(UltimineClient::wheel);
		NeoForge.EVENT_BUS.addListener(UltimineClient::highlight);
		NeoForge.EVENT_BUS.addListener(UltimineClient::renderOutline);
		NeoForge.EVENT_BUS.addListener(UltimineClient::hud);
	}

	private static void keys(RegisterKeyMappingsEvent event) {
		event.register(HOLD);
		event.register(NEXT);
		event.register(PREV);
	}

	private static boolean active(Minecraft mc) {
		return HOLD.isDown() && mc.screen == null && mc.isWindowActive() && mc.player != null
			&& mc.player.connection.hasChannel(UltimineNetwork.INPUT);
	}

	private static void wheel(InputEvent.MouseScrollingEvent event) {
		double delta = event.getScrollDeltaY() == 0 ? event.getScrollDeltaX() : event.getScrollDeltaY();
		if (!active(Minecraft.getInstance()) || !menu() || delta == 0) {
			return;
		}
		event.setCanceled(true);
		scroll -= delta;
		int steps = (int) scroll;
		scroll -= steps;
		mode = Math.floorMod(mode + steps, SHAPES.length);
	}

	private static void highlight(RenderHighlightEvent.Block event) {
		if (PREVIEW.isEmpty() || !active(Minecraft.getInstance())
				|| !event.getTarget().getBlockPos().equals(PREVIEW.getFirst())) {
			return;
		}
		event.setCanceled(true);
	}

	private static void renderOutline(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PREVIEW.isEmpty()) {
			return;
		}
		var mc = Minecraft.getInstance();
		var anchor = PREVIEW.getFirst();
		if (!active(mc) || mc.options.hideGui || !(mc.hitResult instanceof BlockHitResult hit)
				|| hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(anchor)) {
			return;
		}
		var visible = PREVIEW.subList(0, Math.min(256, PREVIEW.size()));
		if (!outlined.equals(visible)) {
			outlined = List.copyOf(visible);
			outline = SelectionOutline.edges(outlined);
		}
		var camera = event.getCamera().getPosition();
		var stack = event.getPoseStack();
		stack.pushPose();
		try {
			stack.translate(anchor.getX() - camera.x, anchor.getY() - camera.y, anchor.getZ() - camera.z);
			OutlineLayers.draw(mc.renderBuffers().bufferSource(), stack.last().pose(), outline);
		} finally {
			stack.popPose();
		}
	}

	private static void tick(ClientTickEvent.Pre event) {
		var mc = Minecraft.getInstance();
		var player = mc.player;
		PREVIEW.clear();
		if (player == null || mc.level == null || !player.connection.hasChannel(UltimineNetwork.INPUT)) {
			sent = -1;
			outlined = List.of();
			outline = List.of();
			scroll = 0;
			return;
		}
		boolean held = active(mc);
		if (!held || !menu()) {
			scroll = 0;
		}
		if (!held) {
			outlined = List.of();
			outline = List.of();
		}
		for (var binding : List.of(NEXT, PREV)) {
			while (binding.consumeClick()) {
				if (held && menu()) {
					mode = Math.floorMod(mode + (binding == NEXT ? 1 : -1), SHAPES.length);
				}
			}
		}
		int value = held ? mode : -1;
		if (sent != value || held && --heartbeat <= 0) {
			PacketDistributor.sendToServer(new UltimineNetwork.Input(value));
			sent = value;
			heartbeat = 10;
		}
		if (held && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			PREVIEW.addAll(Ultimine.select(player, hit.getBlockPos(), hit.getDirection().getOpposite(), SHAPES[mode]));
		}
	}

	private static boolean shiftBound() {
		return HOLD.matches(GLFW.GLFW_KEY_LEFT_SHIFT, 0) || HOLD.matches(GLFW.GLFW_KEY_RIGHT_SHIFT, 0);
	}

	private static boolean menu() {
		return shiftBound() ? Screen.hasControlDown() : Screen.hasShiftDown();
	}

	private static void hud(RenderGuiEvent.Post event) {
		var mc = Minecraft.getInstance();
		if (!active(mc) || mc.options.hideGui) {
			return;
		}
		var g = event.getGuiGraphics();
		var font = mc.font;
		boolean valid = !PREVIEW.isEmpty();
		var status = Component.translatable(PREFIX + (valid ? "active" : "inactive"), PREVIEW.size());
		int range = menu() ? 2 : 0;
		var hint = Component.translatable(PREFIX + "hint", shiftBound() ? "Ctrl" : "Shift");
		int indent = range == 0 ? 0 : 12;
		int width = Math.max(font.width(status), range == 0 ? font.width(hint) : 0);
		var labels = new ArrayList<Component>();
		for (int i = -range; i <= range; i++) {
			var shape = SHAPES[Math.floorMod(mode + i, SHAPES.length)];
			var label = Component.translatable(PREFIX + shape.name().toLowerCase(Locale.ROOT));
			labels.add(label);
			width = Math.max(width, indent + font.width(label));
		}

		// Reserve the first HUD row for the performance overlay.
		int step = font.lineHeight + 2;
		int left = 3, top = step + 4;
		int rows = range == 0 ? 3 : 1 + labels.size();
		int height = rows * step + 6;
		g.fill(left, top, left + width + 12, top + height, 0xC0181818);
		g.renderOutline(left, top, width + 12, height, 0xCC999999);
		int x = left + 6, y = top + 4;
		g.drawString(font, status, x, y, valid ? 0xFF80FF80 : 0xFFFF8080);
		for (int i = 0; i < labels.size(); i++) {
			y += step;
			g.drawString(font, labels.get(i), x + indent, y, i == range ? 0xFFFFFF55 : 0xFFAAAAAA);
			if (range > 0 && i == range) {
				g.drawString(font, ">", x, y, 0xFFFFFF55);
			}
		}
		if (range == 0) {
			g.drawString(font, hint, x, y + step, 0xFFAAAAAA);
		}
	}
}
