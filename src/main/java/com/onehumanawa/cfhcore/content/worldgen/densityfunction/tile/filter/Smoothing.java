package com.onehumanawa.cfhcore.content.worldgen.densityfunction.tile.filter;

import com.onehumanawa.cfhcore.content.worldgen.data.preset.settings.FilterSettings;
import com.onehumanawa.cfhcore.content.worldgen.cell.Cell;
import com.onehumanawa.cfhcore.content.worldgen.cell.heightmap.Levels;
import com.onehumanawa.cfhcore.content.worldgen.noise.NoiseUtil;

public record Smoothing(float smoothingRadius, float smoothingRate, Modifier modifier) implements Filter {
	@Override
	public void apply(Filterable map, int seedX, int seedZ, int iterations) {
		if (iterations <= 0) return;

		int radius = NoiseUtil.round(this.smoothingRadius + 0.5F);
		float radiusSq = this.smoothingRadius * this.smoothingRadius;
		if (radius < 1 || radius > 16) {
			// Preserve unusual custom radii without an unbounded scratch allocation.
			while (iterations-- > 0) this.applyUncached(map, radius, radiusSq);
			return;
		}

		int side = 2 * radius + 1;
		int[] offsets = new int[side * side];
		float[] weights = new float[offsets.length];
		int count = 0;
		// Keep the original dz/dx accumulation order and include zero weights.
		for (int dz = -radius; dz <= radius; ++dz) {
			for (int dx = -radius; dx <= radius; ++dx) {
				float dist2 = (float) (dx * dx + dz * dz);
				if (dist2 <= radiusSq) {
					offsets[count] = (dx << 8) | (dz & 0xFF);
					weights[count++] = 1.0F - dist2 / radiusSq;
				}
			}
		}
		while (iterations-- > 0) this.applyKernel(map, radius, offsets, weights, count);
	}

	private void applyKernel(Filterable map, int radius, int[] offsets, float[] weights, int count) {
		int maxZ = map.getBlockSize().total() - radius;
		int maxX = map.getBlockSize().total() - radius;
		for (int z = radius; z < maxZ; ++z) {
			for (int x = radius; x < maxX; ++x) {
				Cell cell = map.getCellRaw(x, z);
				if (cell.erosionMask) continue;
				float total = 0.0F;
				float weightSum = 0.0F;
				for (int i = 0; i < count; ++i) {
					int offset = offsets[i];
					Cell neighbour = map.getCellRaw(x + (offset >> 8), z + (byte) offset);
					if (!neighbour.isAbsent()) {
						float weight = weights[i];
						total += neighbour.height * weight;
						weightSum += weight;
					}
				}
				if (weightSum > 0.0F) {
					float dif = cell.height - total / weightSum;
					cell.height -= this.modifier.modify(cell, dif * this.smoothingRate);
				}
			}
		}
	}

	private void applyUncached(Filterable cellMap, int radius, float radiusSq) {
		int maxZ = cellMap.getBlockSize().total() - radius;
		int maxX = cellMap.getBlockSize().total() - radius;
		for (int z = radius; z < maxZ; ++z) {
			for (int x = radius; x < maxX; ++x) {
				Cell cell = cellMap.getCellRaw(x, z);
				if (!cell.erosionMask) {
					float total = 0.0F;
					float weights = 0.0F;
					for (int dz = -radius; dz <= radius; ++dz) {
						for (int dx = -radius; dx <= radius; ++dx) {
							float dist2 = (float) (dx * dx + dz * dz);
							if (dist2 <= radiusSq) {
								int px = x + dx;
								int pz = z + dz;
								Cell neighbour = cellMap.getCellRaw(px, pz);
								if (!neighbour.isAbsent()) {
									float value = neighbour.height;
									float weight = 1.0F - dist2 / radiusSq;
									total += value * weight;
									weights += weight;
								}
							}
						}
					}
					if (weights > 0.0F) {
						float dif = cell.height - total / weights;
						cell.height -= this.modifier.modify(cell, dif * this.smoothingRate);
					}
				}
			}
		}
	}

	public static Smoothing make(FilterSettings.Smoothing settings, Levels levels) {
		return new Smoothing(settings.smoothingRadius, settings.smoothingRate, Modifier.range(levels.ground(1), levels.ground(120)).invert());
	}
}
