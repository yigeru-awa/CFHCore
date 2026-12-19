package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.onehumanawa.cfhcore.foundation.optimization.algorithm.PipeFrontier;

import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;

@Mixin(value = TrackGraph.class, remap = false)
abstract class TrackGraphMixin {
	@Shadow Map<TrackNode, Map<TrackNode, TrackEdge>> connectionsByNode;

	/**
	 * @author CFHCore
	 * @reason Allocate Create's fresh mutable fallback only for missing nodes on the pathfinding hot path.
	 */
	@Overwrite
	public Map<TrackNode, TrackEdge> getConnectionsFrom(TrackNode node) {
		if (node == null) {
			return null;
		}
		Map<TrackNode, TrackEdge> edges = connectionsByNode.get(node);
		return edges != null || connectionsByNode.containsKey(node) ? edges : new HashMap<>();
	}

	/** Replace only the local FIFO allocation in findDisconnectedGraphs. Preserve breadth-first split order. */
	@Redirect(method = "findDisconnectedGraphs", at = @At(value = "NEW", target = "()Ljava/util/ArrayList;"),
			require = 1, allow = 1)
	private ArrayList<?> cfhcore$splitQueue() {
		return new PipeFrontier<>();
	}
}
