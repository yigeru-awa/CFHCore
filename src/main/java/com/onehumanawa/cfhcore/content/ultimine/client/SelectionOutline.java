package com.onehumanawa.cfhcore.content.ultimine.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Outline the union of slightly inflated blocks in anchor-relative coordinates. A thin diagonal vein can
 * span millions of empty voxels, so only visit the line segments touched by selected blocks.
 */
final class SelectionOutline {
	record Edge(float x, float y, float z, float endX, float endY, float endZ) {}

	private static final double OFFSET = 0.005;
	private static final List<Edge> SINGLE = List.copyOf(box(new AABB(BlockPos.ZERO)));
	private static final int[] U_MASK = {0b1010, 0b1111, 0b1111, 0b0101};
	private static final int[] V_MASK = {0b1100, 0b1111, 0b1111, 0b0011};

	private SelectionOutline() {}

	static List<Edge> edges(List<BlockPos> cells) {
		if (cells.isEmpty()) {
			return List.of();
		}
		if (cells.size() == 1) {
			return SINGLE;
		}
		var anchor = cells.getFirst();
		var bounds = BoundingBox.encapsulatingPositions(cells).orElseThrow();
		long volume = (long) bounds.getXSpan() * bounds.getYSpan() * bounds.getZSpan();
		if (volume == cells.size() && new HashSet<>(cells).size() == cells.size()) {
			return box(AABB.of(bounds).move(-anchor.getX(), -anchor.getY(), -anchor.getZ()));
		}
		var edges = new ArrayList<Edge>();
		// Each axis has four cuts in each transverse direction and three intervals along the line.
		var segments = new Long2ByteOpenHashMap(cells.size() * 4 * 4 * 3);
		for (var axis : Axis.values()) {
			segments.clear();
			for (var cell : cells) {
				int x = 2 * (cell.getX() - anchor.getX());
				int y = 2 * (cell.getY() - anchor.getY());
				int z = 2 * (cell.getZ() - anchor.getZ());
				switch (axis) {
					case X -> cover(segments, y, z, x);
					case Y -> cover(segments, z, x, y);
					case Z -> cover(segments, x, y, z);
				}
			}
			collect(edges, segments, axis);
		}
		return edges;
	}

	/** Lines, complete planes and tunnels have no internal edges. */
	private static List<Edge> box(AABB bounds) {
		var edges = new ArrayList<Edge>(12);
		Shapes.create(bounds.inflate(OFFSET)).forAllEdges((x, y, z, u, v, w) ->
			edges.add(new Edge((float) x, (float) y, (float) z, (float) u, (float) v, (float) w)));
		return edges;
	}

	/** The four bits describe occupied quadrants around the segment, including overlapping blocks. */
	private static void cover(Long2ByteOpenHashMap segments, int u, int v, int start) {
		for (int i = 0; i < 4; i++) {
			for (int j = 0; j < 4; j++) {
				int mask = U_MASK[i] & V_MASK[j];
				for (int t = start; t < start + 3; t++) {
					long key = BlockPos.asLong(u + i, v + j, t);
					segments.put(key, (byte) (segments.get(key) | mask));
				}
			}
		}
	}

	private static boolean edge(int mask) {
		// One or three quadrants form a corner. Two opposing quadrants meet at an edge, too.
		return (Integer.bitCount(mask) & 1) != 0 || mask == 0b0110 || mask == 0b1001;
	}

	private static void collect(List<Edge> edges, Long2ByteOpenHashMap segments, Axis axis) {
		var iterator = segments.long2ByteEntrySet().fastIterator();
		while (iterator.hasNext()) {
			var entry = iterator.next();
			if (!edge(entry.getByteValue())) {
				continue;
			}
			long key = entry.getLongKey();
			int u = BlockPos.getX(key);
			int v = BlockPos.getY(key);
			int start = BlockPos.getZ(key);
			if (edge(segments.get(BlockPos.asLong(u, v, start - 1)))) {
				continue;
			}
			int end = start + 1;
			while (edge(segments.get(BlockPos.asLong(u, v, end)))) {
				end++;
			}
			float a = coordinate(u);
			float b = coordinate(v);
			float from = coordinate(start);
			float to = coordinate(end);
			edges.add(switch (axis) {
				case X -> new Edge(from, a, b, to, a, b);
				case Y -> new Edge(b, from, a, b, to, a);
				case Z -> new Edge(a, b, from, a, b, to);
			});
		}
	}

	/** The two cuts at an integer boundary are immediately before and after the boundary. */
	private static float coordinate(int cut) {
		return (float) (Math.floorDiv(cut, 2) + ((cut & 1) == 0 ? -OFFSET : OFFSET));
	}
}
