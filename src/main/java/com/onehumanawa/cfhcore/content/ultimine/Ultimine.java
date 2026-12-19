package com.onehumanawa.cfhcore.content.ultimine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** A short-lived held key authorizes at most one bounded batch per successful break. */
public final class Ultimine {
	private record Held(MiningShape shape, int expires) {}
	private record Start(ServerLevel level, BlockPos pos, BlockState state, ItemStack tool,
			boolean hadTool, List<BlockPos> positions, List<BlockState> states) {}

	private static final Map<ServerPlayer, Held> HELD = new WeakHashMap<>();
	private static final Map<ServerPlayer, Start> PENDING = new WeakHashMap<>();
	private static final Map<ServerPlayer, Long> LAST = new WeakHashMap<>();
	private static final Map<ServerPlayer, Double> DEBT = new WeakHashMap<>();
	private static boolean processing;
	private static ServerPlayer breaker;
	private static BlockPos source, destination;

	private Ultimine() {}

	public static void register(ModContainer container) {
		container.registerConfig(ModConfig.Type.SERVER, MiningRules.SPEC, "cfhcore-ultimine.toml");
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Ultimine::begin);
		NeoForge.EVENT_BUS.addListener(Ultimine::finish);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Ultimine::use);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Ultimine::drops);
	}

	public static void input(ServerPlayer player, int mode) {
		if (mode < 0 || mode >= MiningShape.values().length) {
			HELD.remove(player);
		} else {
			HELD.put(player, new Held(MiningShape.values()[mode], player.tickCount + 30));
		}
	}

	public static boolean ready(Player player, ItemStack tool) {
		var food = player.getFoodData();
		return MiningRules.SPEC.isLoaded() && player.isAlive() && !player.isSpectator()
			&& player.getAbilities().mayBuild && player.getMainHandItem() == tool
			&& !tool.is(MiningRules.DENIED) && !tool.is(MiningRules.STRICT)
			&& !player.getOffhandItem().is(MiningRules.STRICT)
			&& (player.isCreative() || food.getFoodLevel() > 0
				&& food.getExhaustionLevel() <= 4 * (food.getSaturationLevel() + food.getFoodLevel())
				&& (!MiningRules.TOOL.get() || tool.isDamageableItem() || tool.is(MiningRules.INCLUDED))
				&& (!tool.isDamageableItem() || tool.getMaxDamage() - tool.getDamageValue() > MiningRules.RESERVE.get()));
	}

	private static boolean equivalent(BlockState seed, BlockState state) {
		if (state.is(seed.getBlock()) || seed.getBlock() instanceof CropBlock && state.getBlock() instanceof CropBlock
				|| seed.is(BlockTags.BASE_STONE_OVERWORLD) && state.is(BlockTags.BASE_STONE_OVERWORLD)) {
			return true;
		}
		return seed.getTags().anyMatch(tag -> {
			var id = tag.location();
			return id.getPath().startsWith("ores/") && (id.getNamespace().equals("c") || id.getNamespace().equals("forge"))
				&& state.is(tag);
		});
	}

	public static List<BlockPos> select(Player player, BlockPos origin, Direction forward, MiningShape shape) {
		var level = player.level();
		var tool = player.getMainHandItem();
		var seed = level.getBlockState(origin);
		if (!ready(player, tool) || !eligible(level, origin, seed, tool, player.isCreative())) {
			return List.of();
		}
		var result = new ArrayList<BlockPos>();
		result.add(origin.immutable());
		float hardness = seed.getDestroySpeed(level, origin);
		shape.visit(origin, forward, player.getDirection(), MiningRules.MAX.get(), crop(seed), pos -> {
			if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
				return false;
			}
			var state = level.getBlockState(pos);
			if (!eligible(level, pos, state, tool, player.isCreative())) {
				return false;
			}
			if (shape == MiningShape.VEIN || !player.isCreative() && state.getDestroySpeed(level, pos) > hardness) {
				if (!equivalent(seed, state)) {
					return false;
				}
			}
			return result.add(pos);
		});
		if (shape == MiningShape.VEIN) {
			result.sort(Comparator.comparingDouble(origin::distSqr));
		}
		return result;
	}

	private static boolean eligible(Level level, BlockPos pos, BlockState state, ItemStack tool, boolean creative) {
		return !state.isAir() && !state.liquid() && !MiningRules.blocked(state)
			&& (creative || state.getDestroySpeed(level, pos) >= 0
				&& (!MiningRules.VALID.get() || !state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state)));
	}

	private static boolean cooled(ServerPlayer player) {
		return Util.getMillis() - LAST.getOrDefault(player, 0L) >= MiningRules.COOLDOWN.get();
	}

	private static int cost(ServerPlayer player) {
		return (int) (DEBT.getOrDefault(player, 0.0) + MiningRules.XP.get());
	}

	private static void charge(ServerPlayer player) {
		if (!player.isCreative()) {
			player.causeFoodExhaustion((float) (MiningRules.COST.get() * 0.005));
			int xp = cost(player);
			DEBT.put(player, DEBT.getOrDefault(player, 0.0) + MiningRules.XP.get() - xp);
			if (xp > 0) {
				player.giveExperiencePoints(-xp);
			}
			LAST.put(player, Util.getMillis());
		}
	}

	private static void begin(BlockEvent.BreakEvent event) {
		if (processing || event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player)
				|| player instanceof FakePlayer || PENDING.containsKey(player)) {
			return;
		}
		Held held = HELD.get(player);
		if (held == null || player.tickCount >= held.expires) {
			return;
		}
		var tool = player.getMainHandItem();
		var state = event.getState();
		var pos = event.getPos().immutable();
		if (!ready(player, tool) || !cooled(player)
				|| !player.canInteractWithBlock(pos, 0)) {
			return;
		}
		var hit = player.pick(player.blockInteractionRange(), 1, false);
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK && block.getBlockPos().equals(pos)) {
			var positions = select(player, pos, block.getDirection().getOpposite(), held.shape);
			if (positions.size() > 1) {
				PENDING.put(player, new Start(player.serverLevel(), pos, state, tool, !tool.isEmpty(),
					positions, positions.stream().map(player.serverLevel()::getBlockState).toList()));
			}
		}
	}

	private static void finish(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) {
			return;
		}
		Start start = PENDING.remove(player);
		if (start == null || player.serverLevel() != start.level || !ready(player, start.tool)
				|| !start.level.hasChunkAt(start.pos) || start.level.getBlockState(start.pos).is(start.state.getBlock())) {
			return;
		}
		breaker = player;
		destination = start.pos;
		// BreakEvent is pre-removal. Only expand after the server actually removed the seed block.
		processing = true;
		try {
			for (int i = 1; i < start.positions.size(); i++) {
				if (start.hadTool && start.tool.isEmpty() || !ready(player, start.tool)
						|| !player.isCreative() && player.totalExperience < cost(player)) {
					break;
				}
				source = start.positions.get(i);
				if (mine(player, start, source, start.states.get(i))) {
					charge(player);
				} else if (MiningRules.STOP.get()) {
					break;
				}
			}
		} finally {
			breaker = null;
			processing = false;
		}
	}

	private static void drops(BlockDropsEvent event) {
		if (breaker != null && event.getBreaker() == breaker && event.getPos().equals(source)) {
			for (var drop : event.getDrops()) {
				drop.setPos(Vec3.atCenterOf(destination));
			}
		}
	}

	private static boolean crop(BlockState state) {
		return state.getBlock() instanceof CropBlock || state.getBlock() instanceof CocoaBlock
			|| state.getBlock() instanceof SweetBerryBushBlock;
	}

	private static boolean harvest(ServerPlayer player, BlockPos pos, BlockPos origin, BlockState state) {
		BlockState planted;
		if (state.getBlock() instanceof CropBlock plant && plant.isMaxAge(state)) {
			planted = plant.getStateForAge(0);
		} else if (state.getBlock() instanceof CocoaBlock && state.getValue(CocoaBlock.AGE) == 2) {
			planted = state.setValue(CocoaBlock.AGE, 0);
		} else if (state.getBlock() instanceof SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE) >= 2) {
			planted = state.setValue(SweetBerryBushBlock.AGE, 1);
		} else {
			return false;
		}
		var level = player.serverLevel();
		if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled()
				|| level.getBlockState(pos) != state) {
			return false;
		}
		var drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), player, player.getMainHandItem());
		if (!level.setBlock(pos, planted, Block.UPDATE_ALL)) {
			return false;
		}
		boolean seed = !(state.getBlock() instanceof SweetBerryBushBlock);
		for (var stack : drops) {
			if (seed && Block.byItem(stack.getItem()) == state.getBlock()) {
				stack.shrink(1);
				seed = false;
			}
			Block.popResource(level, origin, stack);
		}
		return true;
	}

	private static void use(PlayerInteractEvent.RightClickBlock event) {
		if (processing || event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND
				|| !(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer
				|| event.getUseBlock() == TriState.FALSE || event.getUseItem() == TriState.FALSE) {
			return;
		}
		var held = HELD.get(player);
		var origin = event.getPos();
		var level = player.serverLevel();
		var seed = level.getBlockState(origin);
		var tool = player.getMainHandItem();
		if (!ready(player, tool) || !player.canInteractWithBlock(origin, 0) || !cooled(player)
				|| MiningRules.blocked(seed)) {
			return;
		}
		boolean chain = held != null && player.tickCount < held.expires;
		boolean harvest = crop(seed) && MiningRules.CROPS.get();
		if (chain) {
			var hit = player.pick(player.blockInteractionRange(), 1, false);
			if (!(hit instanceof BlockHitResult block) || block.getType() != HitResult.Type.BLOCK
					|| !origin.equals(block.getBlockPos())) {
				return;
			}
		}
		if (!harvest && (!chain || !MiningRules.TOOLS.get() || !usable(player, origin, seed))) {
			return;
		}
		var positions = chain ? select(player, origin, event.getHitVec().getDirection().getOpposite(), held.shape)
			: List.of(origin);
		processing = true;
		int changed = 0;
		try {
			for (var pos : positions) {
				if (player.serverLevel() != level || !ready(player, tool)
						|| changed > 0 && !player.isCreative() && player.totalExperience < cost(player)) {
					break;
				}
				if (!level.hasChunkAt(pos) || !level.mayInteract(player, pos) || !level.getWorldBorder().isWithinBounds(pos)) {
					continue;
				}
				var state = level.getBlockState(pos);
				boolean done;
				if (harvest) {
					done = equivalent(seed, state) && harvest(player, pos, origin, state);
				} else {
					if (!usable(player, pos, state)) {
						continue;
					}
					var hit = top(pos);
					if (!pos.equals(origin)) {
						var check = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player,
							InteractionHand.MAIN_HAND, pos, hit));
						if (check.isCanceled() || check.getUseItem() == TriState.FALSE || check.getUseBlock() == TriState.FALSE) {
							continue;
						}
					}
					done = tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
				}
				if (done && ++changed > 1) {
					charge(player);
				}
			}
		} finally {
			processing = false;
		}
		if (changed > 0) {
			event.setCancellationResult(InteractionResult.SUCCESS);
			event.setCanceled(true);
			player.swing(InteractionHand.MAIN_HAND, true);
		}
	}

	private static BlockHitResult top(BlockPos pos) {
		return new BlockHitResult(Vec3.atBottomCenterOf(pos.above()), Direction.UP, pos, false);
	}

	private static boolean usable(ServerPlayer player, BlockPos pos, BlockState state) {
		var ctx = new UseOnContext(player, InteractionHand.MAIN_HAND, top(pos));
		for (var ability : List.of(ItemAbilities.AXE_STRIP, ItemAbilities.SHOVEL_FLATTEN, ItemAbilities.HOE_TILL)) {
			if (ctx.getItemInHand().canPerformAction(ability) && state.getToolModifiedState(ctx, ability, true) != null) {
				return true;
			}
		}
		return false;
	}

	private static boolean mine(ServerPlayer player, Start start, BlockPos pos, BlockState expected) {
		var level = start.level;
		if (player.serverLevel() != level || !ready(player, start.tool) || !level.hasChunkAt(pos)
				|| !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)) {
			return false;
		}
		var state = level.getBlockState(pos);
		if (state != expected || !eligible(level, pos, state, start.tool, player.isCreative())
				|| !player.isCreative() && state.getDestroySpeed(level, pos) > start.state.getDestroySpeed(level, start.pos)
					&& !equivalent(start.state, state)
				|| !player.gameMode.destroyBlock(pos) || level.getBlockState(pos).is(state.getBlock())) {
			return false;
		}
		return true;
	}
}
