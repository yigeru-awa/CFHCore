package com.onehumanawa.cfhcore.content.ultimine;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.onehumanawa.cfhcore.content.ultimine.MiningSelection.Target;
import com.onehumanawa.cfhcore.content.ultimine.MiningSession.PendingBreak;

/** Server-thread event bridge. A successful initial break authorizes one bounded batch. */
public final class Ultimine {
	private static final Map<ServerPlayer, MiningSession> SESSIONS = new WeakHashMap<>();

	// Native break and use events re-enter these hooks synchronously. Redirect only this batch's own drops.
	private static ServerPlayer actingPlayer;
	private static BlockPos minedPosition;
	private static Vec3 dropCenter;

	private Ultimine() {}

	public static void register(ModContainer container) {
		container.registerConfig(ModConfig.Type.SERVER, MiningRules.SPEC, "cfhcore-ultimine.toml");
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Ultimine::begin);
		NeoForge.EVENT_BUS.addListener(Ultimine::finish);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Ultimine::use);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Ultimine::drops);
		NeoForge.EVENT_BUS.addListener(Ultimine::logout);
	}

	private static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			SESSIONS.remove(player);
		}
	}

	public static void input(ServerPlayer player, int mode) {
		if (mode >= 0 && mode < MiningShape.MODES.size()) {
			SESSIONS.computeIfAbsent(player, ignored -> new MiningSession())
				.hold(MiningShape.MODES.get(mode), player.tickCount);
		} else {
			var session = SESSIONS.get(player);
			if (session != null) {
				session.release();
			}
		}
	}

	private static boolean canPay(ServerPlayer player, MiningSession session) {
		return player.isCreative() || player.totalExperience >= session.cost(MiningRules.EXPERIENCE_PER_BLOCK.get());
	}

	private static void charge(ServerPlayer player, MiningSession session) {
		if (!player.isCreative()) {
			player.causeFoodExhaustion((float) (MiningRules.EXHAUSTION_PER_BLOCK.get() * 0.005));
			int xp = session.charge(MiningRules.EXPERIENCE_PER_BLOCK.get(), Util.getMillis());
			if (xp > 0) {
				player.giveExperiencePoints(-xp);
			}
		}
	}

	private static BlockHitResult targetedBlock(ServerPlayer player, BlockPos origin) {
		var hit = player.pick(player.blockInteractionRange(), 1, false);
		return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
			&& block.getBlockPos().equals(origin) ? block : null;
	}

	private static void begin(BlockEvent.BreakEvent event) {
		if (actingPlayer != null || event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player)
				|| player instanceof FakePlayer) {
			return;
		}
		var session = SESSIONS.get(player);
		if (session == null || session.hasPendingBreak()) {
			return;
		}
		var shape = session.held(player.tickCount);
		var tool = player.getMainHandItem();
		var pos = event.getPos().immutable();
		if (shape == null || !MiningRules.ready(player, tool) || !player.canInteractWithBlock(pos, 0)
				|| !session.cooled(Util.getMillis(), MiningRules.COOLDOWN_MILLIS.get())) {
			return;
		}
		var hit = targetedBlock(player, pos);
		if (hit == null) {
			return;
		}
		var level = player.serverLevel();
		var selection = new MiningSelection(level.getBlockState(pos));
		var targets = selection.targets(player, pos, hit.getDirection().getOpposite(), shape);
		if (!targets.isEmpty()) {
			session.queue(new PendingBreak(level, pos, event.getState(), tool, !tool.isEmpty(), targets));
		}
	}

	private static void finish(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		var session = SESSIONS.get(player);
		if (session == null || !session.hasPendingBreak()) {
			return;
		}
		// BreakEvent is pre-removal. Only expand after the server actually removed the seed block.
		var start = session.takePendingBreak();
		var level = start.level();
		if (player.serverLevel() != level || !MiningRules.ready(player, start.tool())
				|| !level.hasChunkAt(start.pos()) || level.getBlockState(start.pos()).is(start.state().getBlock())) {
			return;
		}
		var selection = new MiningSelection(start.state());
		actingPlayer = player;
		dropCenter = Vec3.atCenterOf(start.pos());
		try {
			for (var target : start.targets()) {
				if (start.hadTool() && start.tool().isEmpty() || !MiningRules.ready(player, start.tool())
						|| !canPay(player, session)) {
					break;
				}
				minedPosition = target.pos();
				if (mine(player, start, selection, target)) {
					charge(player, session);
				} else if (MiningRules.STOP_ON_FAILURE.get()) {
					break;
				}
			}
		} finally {
			actingPlayer = null;
			minedPosition = null;
			dropCenter = null;
		}
	}

	private static void drops(BlockDropsEvent event) {
		if (dropCenter != null && event.getBreaker() == actingPlayer && event.getPos().equals(minedPosition)) {
			for (var drop : event.getDrops()) {
				drop.setPos(dropCenter);
			}
		}
	}

	private static void use(PlayerInteractEvent.RightClickBlock event) {
		if (actingPlayer != null || event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND
				|| !(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer
				|| event.getUseBlock() == TriState.FALSE || event.getUseItem() == TriState.FALSE) {
			return;
		}
		var origin = event.getPos();
		var level = player.serverLevel();
		var seed = level.getBlockState(origin);
		var session = SESSIONS.get(player);
		var shape = session == null ? null : session.held(player.tickCount);
		boolean crop = MiningSelection.crop(seed);
		if (shape == null && !crop) {
			return;
		}
		var tool = player.getMainHandItem();
		if (!MiningRules.ready(player, tool) || !player.canInteractWithBlock(origin, 0)) {
			return;
		}
		boolean harvest = crop && MiningRules.HARVEST_CROPS.get();
		if (!harvest && (shape == null || !MiningRules.USE_TOOLS.get())) {
			return;
		}
		if (session == null) {
			// A single crop can be harvested without ever pressing the chain key.
			session = new MiningSession();
			SESSIONS.put(player, session);
		}
		var selection = new MiningSelection(seed);
		if (selection.blocked() || !session.cooled(Util.getMillis(), MiningRules.COOLDOWN_MILLIS.get())) {
			return;
		}
		if (shape != null && targetedBlock(player, origin) == null
				|| !harvest && !MiningInteraction.usable(player, origin, seed)) {
			return;
		}
		var positions = shape == null ? List.of(origin)
			: selection.positions(player, origin, event.getHitVec().getDirection().getOpposite(), shape);
		actingPlayer = player;
		int changed = 0;
		try {
			for (var pos : positions) {
				if (player.serverLevel() != level || !MiningRules.ready(player, tool)
						|| changed > 0 && !canPay(player, session)) {
					break;
				}
				if (!level.hasChunkAt(pos) || !level.mayInteract(player, pos)
						|| !level.getWorldBorder().isWithinBounds(pos)) {
					continue;
				}
				var state = level.getBlockState(pos);
				boolean done = harvest
					? selection.matches(state) && MiningInteraction.harvest(player, pos, origin, state)
					: MiningInteraction.useTool(player, pos, origin, state, tool);
				if (done && ++changed > 1) {
					charge(player, session);
				}
			}
		} finally {
			actingPlayer = null;
		}
		if (changed > 0) {
			event.setCancellationResult(InteractionResult.SUCCESS);
			event.setCanceled(true);
			player.swing(InteractionHand.MAIN_HAND, true);
		}
	}

	private static boolean mine(ServerPlayer player, PendingBreak start, MiningSelection selection, Target target) {
		var level = start.level();
		var pos = target.pos();
		if (player.serverLevel() != level || !level.hasChunkAt(pos)
				|| !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)) {
			return false;
		}
		var state = level.getBlockState(pos);
		if (state != target.state() || !selection.eligible(level, pos, state, start.tool(), player.isCreative())) {
			return false;
		}
		if (!player.isCreative() && state.getDestroySpeed(level, pos) > start.state().getDestroySpeed(level, start.pos())
				&& !selection.matches(state)) {
			return false;
		}
		return player.gameMode.destroyBlock(pos) && !level.getBlockState(pos).is(state.getBlock());
	}
}
