package com.onehumanawa.cfhcore.foundation.optimization.algorithm;

import net.minecraft.core.BlockPos;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;

/** A belt inventory owns the segment geometry for its controller, never the contents of a segment. */
public interface BeltPositions {
	/** Returns Create's immutable position for the current state, origin, length and offset. */
	BlockPos cfhcore$segment(BeltBlockEntity controller, int offset);

	/** Keep the original lookup available if only part of the optional optimization applied. */
	static BlockPos lookup(Object inventory, BeltBlockEntity controller, int offset) {
		if (inventory instanceof BeltPositions cache) {
			return cache.cfhcore$segment(controller, offset);
		}
		return BeltHelper.getPositionForOffset(controller, offset);
	}
}
