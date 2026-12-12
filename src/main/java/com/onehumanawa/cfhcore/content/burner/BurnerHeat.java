package com.onehumanawa.cfhcore.content.burner;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;

/** Tick-based fuel accounting shared by manual and automated insertion. The block owns creative heat. */
public final class BurnerHeat {
	private static final int CAPACITY = BlazeBurnerBlockEntity.MAX_HEAT_CAPACITY;
	private static final int REFILL_THRESHOLD = BlazeBurnerBlockEntity.INSERTION_THRESHOLD;
	private int remaining;
	private boolean superheated;

	public void restore(int ticks, boolean special) {
		remaining = Math.max(0, ticks);
		superheated = special && remaining > 0;
	}

	public int remaining() {
		return remaining;
	}

	public HeatLevel level() {
		if (remaining == 0) {
			return HeatLevel.SMOULDERING;
		}
		if (superheated) {
			return HeatLevel.SEETHING;
		}
		return remaining < CAPACITY / 80 ? HeatLevel.FADING : HeatLevel.KINDLED;
	}

	/** A cake replaces ordinary heat. Only players can top up normal fuel above Create's refill threshold. */
	public boolean feed(int ticks, boolean special, boolean manual, boolean simulate) {
		if (ticks <= 0 || superheated && !special) {
			return false;
		}
		long next = ticks;
		if (special == superheated) {
			next += remaining;
			if (remaining > REFILL_THRESHOLD) {
				if (!manual || special || remaining >= CAPACITY) {
					return false;
				}
				next = Math.min(CAPACITY, next);
			}
		}
		if (!simulate) {
			restore((int) Math.min(Integer.MAX_VALUE, next), special);
		}
		return true;
	}

	/** A spent cake leaves a half tank of ordinary heat, as in Create. */
	public void tick() {
		if (remaining > 0 && --remaining == 0 && superheated) {
			restore(CAPACITY / 2, false);
		}
	}
}
