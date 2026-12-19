package com.onehumanawa.cfhcore.content.ultimine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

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
		verifyOrder();
		verifySession();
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

	private static void verifySession() {
		var session = new MiningSession();
		int tick = Integer.MAX_VALUE - 10;
		session.hold(MiningShape.PLANE, tick);
		if (session.held(tick + 29) != MiningShape.PLANE || session.held(tick + 30) != null) {
			throw new AssertionError("Heartbeat expiry changed across the tick counter boundary");
		}
		var start = new MiningSession.PendingBreak(null, BlockPos.ZERO, null, null, false, List.of());
		session.hold(MiningShape.LINE, 100);
		session.queue(start);
		session.release();
		if (session.held(101) != null || !session.hasPendingBreak() || session.takePendingBreak() != start
				|| session.hasPendingBreak() || session.takePendingBreak() != null) {
			throw new AssertionError("Releasing the key lost or replayed a pending break");
		}
		double remainder = 0;
		for (double price : new double[] {0, 0.25, 0.25, 0, 1.5, 7.75, 0.75, 9999.5}) {
			int expected = (int) (remainder + price);
			if (session.cost(price) != expected || session.charge(price, 1000) != expected) {
				throw new AssertionError("Experience rounding changed at " + price);
			}
			remainder = remainder + price - expected;
			session.release();
		}
		if (session.cooled(1049, 50) || !session.cooled(1050, 50) || !session.cooled(1000, 0)) {
			throw new AssertionError("Cooldown boundary changed");
		}
	}

	private static void verifyOrder() {
		if (!MiningShape.MODES.equals(List.of(MiningShape.VEIN, MiningShape.LINE, MiningShape.PLANE,
				MiningShape.TUNNEL, MiningShape.DOWN, MiningShape.UP))) {
			throw new AssertionError("The mode values on the wire changed");
		}
		var seed = new BlockPos(-29_999_900, -31, 29_999_900);
		var inspected = new ArrayList<BlockPos>();
		MiningShape.VEIN.visit(seed, Direction.DOWN, pos -> {
			inspected.add(pos);
			return false;
		});
		if (inspected.size() != 26 || !inspected.getFirst().equals(seed.offset(-1, -1, -1))
				|| !inspected.get(13).equals(seed.south()) || !inspected.getLast().equals(seed.offset(1, 1, 1))) {
			throw new AssertionError("Vein boundary order changed");
		}
		inspected.clear();
		MiningShape.VEIN.visit(seed, Direction.DOWN, Direction.NORTH, 32, true, pos -> {
			inspected.add(pos);
			return false;
		});
		if (inspected.size() != 26 || !inspected.get(23).equals(seed.offset(2, 0, 2))
				|| !inspected.get(24).equals(seed.above()) || !inspected.getLast().equals(seed.below())) {
			throw new AssertionError("Crop checks must exhaust the horizontal square before moving vertically");
		}
		if (MiningShape.VEIN.visit(seed, Direction.DOWN, Direction.EAST, 1, false, pos -> {
			throw new AssertionError("Selection visited a second position beyond its limit");
		}) != 1) {
			throw new AssertionError("The origin was not counted");
		}
	}
}
