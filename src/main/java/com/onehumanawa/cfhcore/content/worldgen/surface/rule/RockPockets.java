package com.onehumanawa.cfhcore.content.worldgen.surface.rule;

/** One jittered ellipsoid per 8 x 6 x 8 cell. Sample in world space so pockets cross chunk edges. */
enum RockPockets {
	STONE, ANDESITE, GRANITE, DIORITE;

	static RockPockets sample(int seed, int x, int y, int z) {
		int gx = Math.floorDiv(x, 8);
		int gy = Math.floorDiv(y, 6);
		int gz = Math.floorDiv(z, 8);
		// The radius fills about one quarter of a cell after accounting for overlaps.
		double closest = 3.145 * 3.145;
		RockPockets result = STONE;
		for (int i = 0; i < 8; i++) {
			int a = gx + (i & 1);
			int b = gy + ((i >> 1) & 1);
			int c = gz + (i >> 2);
			long hash = mix(seed ^ a * 0x9E3779B97F4A7C15L ^ b * 0xD1B54A32D192ED03L ^ c * 0x94D049BB133111EBL);
			double dx = x - a * 8 + 2.5 - (hash & 255) * (5.0 / 255);
			double dy = (y - b * 6) * (4.0 / 3) + 2.5 - ((hash >>> 8) & 255) * (5.0 / 255);
			double dz = z - c * 8 + 2.5 - ((hash >>> 16) & 255) * (5.0 / 255);
			double distance = dx * dx + dy * dy + dz * dz;
			if (distance < closest) {
				closest = distance;
				result = switch ((int) ((hash >>> 24) % 5)) {
					case 0 -> GRANITE;
					case 1 -> DIORITE;
					default -> ANDESITE;
				};
			}
		}
		return result;
	}

	private static long mix(long value) {
		value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
		value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
		return value ^ (value >>> 31);
	}
}
