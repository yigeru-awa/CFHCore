package com.onehumanawa.cfhcore.content.ultimine.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Local coordinates keep the small surface offset precise even near the world border. */
final class SelectionOutline {
	record Edge(float x, float y, float z, float endX, float endY, float endZ) {}

	private SelectionOutline() {}

	static List<Edge> edges(List<BlockPos> cells) {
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
