package com.onehumanawa.cfhcore.content.ultimine;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Server-thread state for a single player. Releasing the key never discards a pending break or fractional cost. */
final class MiningSession {
	private static final int INPUT_LIFETIME = 30;

	record PendingBreak(ServerLevel level, BlockPos pos, BlockState state, ItemStack tool,
			boolean hadTool, List<MiningSelection.Target> targets) {}

	private MiningShape shape;
	private int expires;
	private long lastCharge;
	private double remainder;
	private PendingBreak pending;

	void hold(MiningShape shape, int tick) {
		this.shape = shape;
		expires = tick + INPUT_LIFETIME;
	}

	void release() {
		shape = null;
	}

	MiningShape held(int tick) {
		if (tick - expires >= 0) {
			release();
		}
		return shape;
	}

	boolean cooled(long now, int cooldownMillis) {
		return now - lastCharge >= cooldownMillis;
	}

	int cost(double price) {
		return (int) (remainder + price);
	}

	int charge(double price, long now) {
		double total = remainder + price;
		int whole = (int) total;
		remainder = total - whole;
		lastCharge = now;
		return whole;
	}

	boolean hasPendingBreak() {
		return pending != null;
	}

	void queue(PendingBreak start) {
		pending = start;
	}

	PendingBreak takePendingBreak() {
		var start = pending;
		pending = null;
		return start;
	}
}
