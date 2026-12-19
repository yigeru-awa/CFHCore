package com.onehumanawa.cfhcore.content.ultimine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The seed is already counted. Only accepted neighbors expand the selection. */
public enum MiningShape {
	VEIN(64), LINE(64), PLANE(9), TUNNEL(64), DOWN(64), UP(64);

	private static final BlockPos[] NEIGHBORS = offsets(false);
	private static final BlockPos[] CROP_NEIGHBORS = offsets(true);
	public static final List<MiningShape> MODES = List.of(values());

	public final int limit;

	MiningShape(int limit) {
		this.limit = limit;
	}

	public int visit(BlockPos origin, Direction forward, Predicate<BlockPos> accept) {
		return visit(origin, forward, Direction.NORTH, limit, false, accept);
	}

	public int visit(BlockPos origin, Direction forward, Direction facing, int max, boolean crops,
			Predicate<BlockPos> accept) {
		if (max <= 1) {
			return 1;
		}
		if (this == VEIN) {
			return flood(origin, max, crops, accept);
		}
		if (this == LINE || this == DOWN || this == UP) {
			int slope = this == LINE ? 0 : this == UP ? 1 : -1;
			Direction axis = slope != 0 && forward.getAxis().isVertical() ? facing : forward;
			int count = 1;
			int dy = axis.getStepY() + slope;
			while (count < max && accept.test(origin.offset(axis.getStepX() * count, dy * count,
					axis.getStepZ() * count))) {
				count++;
			}
			return count;
		}
		int count = 1;
		for (var center = origin; count < max; center = center.relative(forward)) {
			int before = count;
			for (int i = 0; i < 9 && count < max; i++) {
				int a = i / 3 - 1;
				int b = i % 3 - 1;
				var next = switch (forward.getAxis()) {
					case X -> center.offset(0, a, b);
					case Y -> center.offset(a, 0, b);
					case Z -> center.offset(a, b, 0);
				};
				if (!next.equals(origin) && accept.test(next)) {
					count++;
				}
			}
			if (this == PLANE || before == count) {
				break;
			}
		}
		return count;
	}

	/** Preserve the breadth-first order, including the two vertical crop checks after the horizontal square. */
	private static BlockPos[] offsets(boolean crops) {
		var steps = new ArrayList<BlockPos>(26);
		int radius = crops ? 2 : 1;
		int height = crops ? 0 : 1;
		for (int x = -radius; x <= radius; x++) {
			for (int y = -height; y <= height; y++) {
				for (int z = -radius; z <= radius; z++) {
					if (x != 0 || y != 0 || z != 0) {
						steps.add(new BlockPos(x, y, z));
					}
				}
			}
		}
		if (crops) {
			steps.add(BlockPos.ZERO.above());
			steps.add(BlockPos.ZERO.below());
		}
		return steps.toArray(BlockPos[]::new);
	}

	private static int flood(BlockPos origin, int max, boolean crops, Predicate<BlockPos> accept) {
		var steps = crops ? CROP_NEIGHBORS : NEIGHBORS;
		var queue = new ArrayDeque<BlockPos>();
		var seen = new LongOpenHashSet();
		queue.add(origin);
		seen.add(origin.asLong());
		int count = 1;
		while (!queue.isEmpty() && count < max) {
			var center = queue.remove();
			for (var step : steps) {
				int x = center.getX() + step.getX();
				int y = center.getY() + step.getY();
				int z = center.getZ() + step.getZ();
				// Most neighbors overlap. Create an immutable position only for a new world coordinate.
				if (!seen.add(BlockPos.asLong(x, y, z))) {
					continue;
				}
				var next = new BlockPos(x, y, z);
				if (accept.test(next)) {
					queue.add(next);
					if (++count == max) {
						break;
					}
				}
			}
		}
		return count;
	}
}
