package com.onehumanawa.cfhcore.content.ultimine;

import java.util.HashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import com.onehumanawa.cfhcore.content.ultimine.client.OutlineRegression;

/** Exercise bounds and barriers without loading a client or creating a world. */
public final class MiningRegression {
	private MiningRegression() {}

	public static void main(String[] args) {
		if (!MiningRules.valid("minecraft:stone") || !MiningRules.valid("#minecraft:logs")
				|| MiningRules.valid("#") || MiningRules.valid("minecraft:") || MiningRules.valid("Bad Id")) {
			throw new AssertionError("Invalid blacklist validation");
		}
		OutlineRegression.verify();
		var start = new BlockPos(20, -18, 31);
		for (var face : Direction.values()) {
			for (var shape : MiningShape.values()) {
				var visited = new HashSet<BlockPos>();
				visited.add(start);
				int count = shape.visit(start, face, pos -> {
					if (!visited.add(pos)) {
						throw new AssertionError("Position visited twice");
					}
					var delta = pos.subtract(start);
					int axis = face.getAxis().choose(delta.getX(), delta.getY(), delta.getZ());
					if (shape == MiningShape.PLANE && axis != 0) {
						throw new AssertionError("Out of plane");
					}
					if (shape == MiningShape.LINE && !pos.equals(start.relative(face, visited.size() - 1))) {
						throw new AssertionError("Out of line");
					}
					return true;
				});
				if (count != shape.limit || visited.size() != count) {
					throw new AssertionError("Incorrect batch size");
				}
			}
		}
		if (MiningShape.DOWN.visit(start, Direction.UP, Direction.EAST, 12, false,
				pos -> pos.equals(start.east(1).below())) != 2
				|| MiningShape.UP.visit(start, Direction.NORTH, Direction.EAST, 5, false,
					pos -> pos.getY() - start.getY() == start.getZ() - pos.getZ()) != 5
				|| MiningShape.TUNNEL.visit(start, Direction.SOUTH, pos -> pos.getZ() != start.getZ() + 2) != 18
				|| MiningShape.VEIN.visit(start, Direction.UP, Direction.WEST, 64, true,
					pos -> pos.equals(start.east(2))) != 2) {
			throw new AssertionError("Tunnel direction, barrier or crop spacing changed");
		}
		if (MiningShape.LINE.visit(start, Direction.UP, pos -> !pos.equals(start.above(3))) != 3
				|| MiningShape.VEIN.visit(start, Direction.WEST, pos -> pos.equals(start.above().east())) != 2
				|| MiningShape.VEIN.visit(start, Direction.DOWN, pos -> false) != 1) {
			throw new AssertionError("Barrier or diagonal traversal changed");
		}
	}
}
