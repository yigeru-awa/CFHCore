package com.onehumanawa.cfhcore.content.ultimine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Shared selection policy for client previews and authoritative server actions. */
public final class MiningSelection {
	record Target(BlockPos pos, BlockState state) {}

	private final BlockState seed;
	private final boolean stone;
	private final MiningRules.BlockFilter filter = MiningRules.blockFilter();
	private List<TagKey<Block>> ores;

	MiningSelection(BlockState seed) {
		this.seed = seed;
		stone = seed.is(BlockTags.BASE_STONE_OVERWORLD);
	}

	boolean blocked() {
		return filter.blocked(seed);
	}

	static boolean crop(BlockState state) {
		return state.getBlock() instanceof CropBlock || state.getBlock() instanceof CocoaBlock
			|| state.getBlock() instanceof SweetBerryBushBlock;
	}

	/** Resolve ore tags once for a mixed group. Identical blocks need no tag traversal at all. */
	boolean matches(BlockState state) {
		if (state.is(seed.getBlock()) || seed.getBlock() instanceof CropBlock && state.getBlock() instanceof CropBlock
				|| stone && state.is(BlockTags.BASE_STONE_OVERWORLD)) {
			return true;
		}
		if (ores == null) {
			ores = seed.getTags().filter(tag -> {
				var id = tag.location();
				return id.getPath().startsWith("ores/") && (id.getNamespace().equals("c") || id.getNamespace().equals("forge"));
			}).toList();
		}
		for (int i = 0; i < ores.size(); i++) {
			if (state.is(ores.get(i))) {
				return true;
			}
		}
		return false;
	}

	public static List<BlockPos> select(Player player, BlockPos origin, Direction forward, MiningShape shape) {
		if (!MiningRules.ready(player, player.getMainHandItem())) {
			return List.of();
		}
		return new MiningSelection(player.level().getBlockState(origin)).positions(player, origin, forward, shape);
	}

	List<BlockPos> positions(Player player, BlockPos origin, Direction forward, MiningShape shape) {
		var positions = new ArrayList<BlockPos>();
		positions.add(origin.immutable());
		if (!visitNeighbors(player, origin, forward, shape, (pos, state) -> positions.add(pos))) {
			return List.of();
		}
		if (shape == MiningShape.VEIN) {
			positions.sort(Comparator.comparingDouble(origin::distSqr));
		}
		return positions;
	}

	/** Capture only extra blocks. Vanilla handles the initial break before the server runs this list. */
	List<Target> targets(Player player, BlockPos origin, Direction forward, MiningShape shape) {
		var targets = new ArrayList<Target>();
		visitNeighbors(player, origin, forward, shape, (pos, state) -> targets.add(new Target(pos, state)));
		if (shape == MiningShape.VEIN) {
			targets.sort(Comparator.comparingDouble(target -> origin.distSqr(target.pos())));
		}
		return targets;
	}

	private boolean visitNeighbors(Player player, BlockPos origin, Direction forward, MiningShape shape,
			BiConsumer<BlockPos, BlockState> accept) {
		var level = player.level();
		var tool = player.getMainHandItem();
		boolean creative = player.isCreative();
		if (!eligible(level, origin, seed, tool, creative)) {
			return false;
		}
		float hardness = seed.getDestroySpeed(level, origin);
		shape.visit(origin, forward, player.getDirection(), MiningRules.MAX_BLOCKS.get(), crop(seed), pos -> {
			if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
				return false;
			}
			var state = level.getBlockState(pos);
			if (!eligible(level, pos, state, tool, creative)) {
				return false;
			}
			boolean checkFamily = shape == MiningShape.VEIN || !creative && state.getDestroySpeed(level, pos) > hardness;
			if (checkFamily && !matches(state)) {
				return false;
			}
			accept.accept(pos, state);
			return true;
		});
		return true;
	}

	boolean eligible(Level level, BlockPos pos, BlockState state, ItemStack tool, boolean creative) {
		return !state.isAir() && !state.liquid() && !filter.blocked(state)
			&& (creative || state.getDestroySpeed(level, pos) >= 0
				&& (!MiningRules.REQUIRE_CORRECT_TOOL.get() || !state.requiresCorrectToolForDrops()
					|| tool.isCorrectToolForDrops(state)));
	}
}
