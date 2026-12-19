package com.onehumanawa.cfhcore.content.worldgen.surface.rule;

/** One jittered ellipsoid per 8 x 6 x 8 cell. Sample in world space so pockets cross chunk edges. */
enum RockPockets {
	STONE, ANDESITE, GRANITE, DIORITE;

	private static final int WIDTH = 8;
	private static final int HEIGHT = 6;
	private static final double Y_SCALE = (double) WIDTH / HEIGHT;
	private static final double JITTER = 2.5;
	private static final double STEP = 2 * JITTER / 255;
	// Keep the established 75/15/5/5 distribution and world-seed mapping.
	private static final double RADIUS = 3.145;
	private static final double LIMIT = RADIUS * RADIUS;

	// Exclude corners farther than the radius plus the maximum center jitter on any axis.
	private static final int[] X_CORNERS = candidates(WIDTH, 0, 1);
	private static final int[] Y_CORNERS = candidates(HEIGHT, 1, Y_SCALE);
	private static final int[] Z_CORNERS = candidates(WIDTH, 2, 1);

	private static int[] candidates(int size, int axisBit, double scale) {
		int[] masks = new int[size];
		for (int offset = 0; offset < size; offset++) {
			for (int corner = 0; corner < 8; corner++) {
				int center = ((corner >> axisBit) & 1) * size;
				if (Math.abs(offset - center) * scale <= RADIUS + JITTER) {
					masks[offset] |= 1 << corner;
				}
			}
		}
		return masks;
	}

	/** Each surface context has its own sampler. The same cell supplies up to six consecutive Y values. */
	static final class Sampler {
		private final int seed;
		private final long[] hashes = new long[8];
		private final double[] x2 = new double[8];
		private final double[] yJitter = new double[8];
		private final double[] z2 = new double[8];
		private int columnX;
		private int columnZ;
		private int cellY = Integer.MIN_VALUE;
		private int corners;

		Sampler(int seed) {
			this.seed = seed;
		}

		private void prepare(int x, int gy, int z) {
			columnX = x;
			columnZ = z;
			cellY = gy;
			int gx = Math.floorDiv(x, WIDTH);
			int gz = Math.floorDiv(z, WIDTH);
			corners = X_CORNERS[x - gx * WIDTH] & Z_CORNERS[z - gz * WIDTH];
			for (int mask = corners; mask != 0; mask &= mask - 1) {
				int i = Integer.numberOfTrailingZeros(mask);
				int a = gx + (i & 1);
				int b = gy + ((i >> 1) & 1);
				int c = gz + (i >> 2);
				long hash = mix(seed ^ a * 0x9E3779B97F4A7C15L ^ b * 0xD1B54A32D192ED03L ^ c * 0x94D049BB133111EBL);
				double dx = x - a * WIDTH + JITTER - (hash & 255) * STEP;
				double dz = z - c * WIDTH + JITTER - ((hash >>> 16) & 255) * STEP;
				// The horizontal projection alone rules out most of the remaining corners.
				if (dx * dx + dz * dz >= LIMIT) {
					corners &= ~(1 << i);
					continue;
				}
				hashes[i] = hash;
				x2[i] = dx * dx;
				yJitter[i] = ((hash >>> 8) & 255) * STEP;
				z2[i] = dz * dz;
			}
		}

		RockPockets sample(int x, int y, int z) {
			int gy = Math.floorDiv(y, HEIGHT);
			if (x != columnX || z != columnZ || gy != cellY) {
				prepare(x, gy, z);
			}
			int offset = y - gy * HEIGHT;
			int candidates = corners & Y_CORNERS[offset];
			double closest = LIMIT;
			long nearest = 0;
			// Preserve the original corner order and the order of floating-point operations for ties.
			for (; candidates != 0; candidates &= candidates - 1) {
				int i = Integer.numberOfTrailingZeros(candidates);
				double dy = (offset - ((i >> 1) & 1) * HEIGHT) * Y_SCALE + JITTER - yJitter[i];
				double distance = x2[i] + dy * dy + z2[i];
				if (distance < closest) {
					closest = distance;
					nearest = hashes[i];
				}
			}
			if (closest == LIMIT) {
				return STONE;
			}
			return switch ((int) ((nearest >>> 24) % 5)) {
				case 0 -> GRANITE;
				case 1 -> DIORITE;
				default -> ANDESITE;
			};
		}
	}

	private static long mix(long value) {
		value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
		value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
		return value ^ (value >>> 31);
	}
}
