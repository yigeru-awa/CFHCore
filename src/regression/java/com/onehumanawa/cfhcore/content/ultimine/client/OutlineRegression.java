package com.onehumanawa.cfhcore.content.ultimine.client;

import java.util.List;

import net.minecraft.core.BlockPos;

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
	}
}
