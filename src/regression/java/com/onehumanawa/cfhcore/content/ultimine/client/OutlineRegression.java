package com.onehumanawa.cfhcore.content.ultimine.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.onehumanawa.cfhcore.content.ultimine.client.SelectionOutline.Edge;

public final class OutlineRegression {
	private OutlineRegression() {}

	public static void verify() {
		var a = new BlockPos(29000000, 64, 10);
		var edges = SelectionOutline.edges(List.of(a, a.east(), a.east(2)));
		if (edges.size() != 12 || edges.stream().noneMatch(e -> e.x() < 0 && e.endX() > 3)) {
			throw new AssertionError("Joined cells must form one expanded box without internal seams");
		}
		if (SelectionOutline.edges(List.of(a, a.east(2))).size() != 24) {
			throw new AssertionError("Separated cells must retain both outlines");
		}
		compare(List.of());
		compare(List.of(a, a.east(), a.south(), a.above().east().south(), a.below(2)));
		// Every local corner arrangement, including concave edges and diagonally touching cells.
		for (int bits = 1; bits < 256; bits++) {
			var cells = new ArrayList<BlockPos>();
			for (int i = 0; i < 8; i++) {
				if ((bits & (1 << i)) != 0) {
					cells.add(a.offset(i & 1, (i >> 1) & 1, (i >> 2) & 1));
				}
			}
			compare(cells);
		}
		var random = new Random(7401);
		for (int i = 0; i < 20; i++) {
			var cells = new ArrayList<BlockPos>();
			for (int n = 0; n < 30; n++) {
				cells.add(a.offset(random.nextInt(9) - 4, random.nextInt(9) - 4, random.nextInt(9) - 4));
			}
			compare(cells);
		}
		var diagonal = new ArrayList<BlockPos>();
		for (int i = 0; i < 256; i++) {
			diagonal.add(a.offset(-i, i, i));
		}
		var far = SelectionOutline.edges(diagonal);
		if (far.stream().noneMatch(e -> e.endY() > 256) || far.stream().noneMatch(e -> e.x() < -255)) {
			throw new AssertionError("Long selections lost their end near the world border");
		}
	}

	private static void compare(List<BlockPos> cells) {
		var expected = reference(cells);
		var actual = SelectionOutline.edges(cells);
		if (actual.size() != expected.size() || !new HashSet<>(actual).equals(new HashSet<>(expected))) {
			throw new AssertionError("Changed outline for " + cells + ": " + actual + " instead of " + expected);
		}
	}

	/** Keep the exact vanilla shape union as a small-input oracle, outside of the client render path. */
	private static List<Edge> reference(List<BlockPos> cells) {
		if (cells.isEmpty()) {
			return List.of();
		}
		var parts = new ArrayList<VoxelShape>(cells.size());
		var anchor = cells.getFirst();
		for (var cell : cells) {
			parts.add(Shapes.create(new AABB(cell.subtract(anchor)).inflate(0.005)));
		}
		// Combine balanced pairs before collecting edges, avoiding seams between neighboring cells.
		for (int n = parts.size(); n > 1; n = (n + 1) / 2) {
			for (int i = 0; i < n; i += 2) {
				var part = parts.get(i);
				parts.set(i / 2, i + 1 == n ? part : Shapes.joinUnoptimized(part, parts.get(i + 1), BooleanOp.OR));
			}
		}
		var edges = new ArrayList<Edge>();
		parts.getFirst().forAllEdges((x, y, z, u, v, w) ->
			edges.add(new Edge((float) x, (float) y, (float) z, (float) u, (float) v, (float) w)));
		return edges;
	}
}
