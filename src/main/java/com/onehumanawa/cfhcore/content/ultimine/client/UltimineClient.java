package com.onehumanawa.cfhcore.content.ultimine.client;

import java.util.List;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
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

import com.onehumanawa.cfhcore.content.ultimine.MiningSelection;
import com.onehumanawa.cfhcore.content.ultimine.MiningShape;
import com.onehumanawa.cfhcore.net.UltimineInput;

/** Local estimates never authorize a block break. */
public final class UltimineClient {
	private static final String PREFIX = "cfhcore.ultimine.";
	private static final KeyMapping HOLD = new KeyMapping(PREFIX + "hold", GLFW.GLFW_KEY_GRAVE_ACCENT,
		"key.categories.gameplay");
	private static final KeyMapping NEXT = new KeyMapping(PREFIX + "next", GLFW.GLFW_KEY_UP, "key.categories.gameplay");
	private static final KeyMapping PREV =
		new KeyMapping(PREFIX + "previous", GLFW.GLFW_KEY_DOWN, "key.categories.gameplay");
	private static final int OUTLINE_LIMIT = 256;
	private static final List<KeyMapping> CYCLE_KEYS = List.of(NEXT, PREV);
	private static int selected;
	private static List<BlockPos> preview = List.of();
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
			&& mc.player.connection.hasChannel(UltimineInput.TYPE);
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
		mode = Math.floorMod(mode + steps, MiningShape.MODES.size());
	}

	private static void highlight(RenderHighlightEvent.Block event) {
		if (preview.isEmpty() || !active(Minecraft.getInstance())
				|| !event.getTarget().getBlockPos().equals(preview.getFirst())) {
			return;
		}
		event.setCanceled(true);
	}

	private static void renderOutline(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || preview.isEmpty()) {
			return;
		}
		var mc = Minecraft.getInstance();
		var anchor = preview.getFirst();
		if (!active(mc) || mc.options.hideGui || !(mc.hitResult instanceof BlockHitResult hit)
				|| hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(anchor)) {
			return;
		}
		if (outline.isEmpty()) {
			outline = SelectionOutline.edges(preview);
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
		if (player == null || mc.level == null || !player.connection.hasChannel(UltimineInput.TYPE)) {
			sent = -1;
			updatePreview(List.of());
			scroll = 0;
			return;
		}
		boolean held = active(mc);
		if (!held || !menu()) {
			scroll = 0;
		}
		for (var binding : CYCLE_KEYS) {
			while (binding.consumeClick()) {
				if (held && menu()) {
					mode = Math.floorMod(mode + (binding == NEXT ? 1 : -1), MiningShape.MODES.size());
				}
			}
		}
		int value = held ? mode : -1;
		if (sent != value || held && --heartbeat <= 0) {
			PacketDistributor.sendToServer(new UltimineInput(value));
			sent = value;
			heartbeat = 10;
		}
		if (held && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			updatePreview(MiningSelection.select(player, hit.getBlockPos(), hit.getDirection().getOpposite(),
				MiningShape.MODES.get(mode)));
		} else {
			updatePreview(List.of());
		}
	}

	/** Compare only on game ticks, retain only the portion that can be drawn, and build edges on demand. */
	private static void updatePreview(List<BlockPos> positions) {
		selected = positions.size();
		var visible = selected > OUTLINE_LIMIT ? positions.subList(0, OUTLINE_LIMIT) : positions;
		if (!preview.equals(visible)) {
			preview = List.copyOf(visible);
			outline = List.of();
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
		UltimineHud.draw(event.getGuiGraphics(), mc.font, mode, selected, menu(), shiftBound());
	}
}
