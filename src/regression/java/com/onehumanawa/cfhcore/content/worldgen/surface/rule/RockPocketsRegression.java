package com.onehumanawa.cfhcore.content.worldgen.surface.rule;

/** Fixed snapshots from the original eight-corner sampler, including mixed-sign cells and chunk boundaries. */
public final class RockPocketsRegression {
	private RockPocketsRegression() {}

	public static void main(String[] args) {
		verify(0, -16, -16, -8157959870806814933L);
		verify(8, -29_000_000, 27_900_001, -884022855493787515L);
		verify(Integer.MAX_VALUE, 167, -147, 8415395014553267098L);
		verify(Integer.MIN_VALUE, 284_101, 295_153, -878743513250510143L);
	}

	private static void verify(int seed, int left, int top, long expected) {
		var sampler = new RockPockets.Sampler(seed);
		long fingerprint = 1;
		for (int x = left; x < left + 32; x++) {
			for (int z = top; z < top + 32; z++) {
				for (int y = 127; y >= -64; y--) {
					fingerprint = 31 * fingerprint + sampler.sample(x, y, z).ordinal();
				}
			}
		}
		if (fingerprint != expected) {
			throw new AssertionError("Rock placement changed for seed " + seed + " at " + left + ", " + top);
		}
	}
}
