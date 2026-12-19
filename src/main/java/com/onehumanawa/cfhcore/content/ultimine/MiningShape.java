package com.onehumanawa.cfhcore.content.ultimine;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The seed is already counted. Only accepted neighbors expand the selection. */
public enum MiningShape {
	VEIN(64), LINE(64), PLANE(9), TUNNEL(64), DOWN(64), UP(64);

	public final int limit;

	MiningShape(int limit) {
		this.limit = limit;
	}

	public int visit(BlockPos origin, Direction forward, Predicate<BlockPos> accept) {
		return visit(origin, forward, Direction.NORTH, limit, false, accept);
	}

	public int visit(BlockPos origin, Direction forward, Direction facing, int max, boolean crops,
			Predicate<BlockPos> accept) {
		if (this == VEIN) {
			return flood(origin, max, crops, accept);
		}
		if (this == LINE || this == DOWN || this == UP) {
			int slope = this == LINE ? 0 : this == UP ? 1 : -1;
			Direction axis = slope != 0 && forward.getAxis().isVertical() ? facing : forward;
			int count = 1;
			while (count < max && accept.test(origin.relative(axis, count).above(count * slope))) {
				count++;
			}
			return count;
		}
		int count = 1;
		for (var center = origin; count < max; center = center.relative(forward)) {
			int before = count;
			for (int i = 0; i < 9 && count < max; i++) {
				int a = i / 3 - 1, b = i % 3 - 1;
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

	private int flood(BlockPos origin, int max, boolean crops, Predicate<BlockPos> accept) {
		var queue = new ArrayDeque<BlockPos>();
		var seen = new HashSet<BlockPos>();
		queue.add(origin);
		seen.add(origin);
		int count = 1;
		while (!queue.isEmpty() && count < max) {
			var center = queue.remove();
			for (int i = 0; i < 27; i++) {
				var next = crops ? (i < 25 ? center.offset(i / 5 - 2, 0, i % 5 - 2)
					: center.above(i == 25 ? 1 : -1)) : center.offset(i / 9 - 1, i / 3 % 3 - 1, i % 3 - 1);
				if (seen.add(next) && accept.test(next)) {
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
