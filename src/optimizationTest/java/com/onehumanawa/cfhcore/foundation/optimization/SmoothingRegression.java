package com.onehumanawa.cfhcore.foundation.optimization;

import com.onehumanawa.cfhcore.content.worldgen.cell.Cell;
import com.onehumanawa.cfhcore.content.worldgen.densityfunction.tile.Size;
import com.onehumanawa.cfhcore.content.worldgen.densityfunction.tile.filter.Filterable;
import com.onehumanawa.cfhcore.content.worldgen.densityfunction.tile.filter.Modifier;
import com.onehumanawa.cfhcore.content.worldgen.densityfunction.tile.filter.Smoothing;
import com.onehumanawa.cfhcore.content.worldgen.noise.NoiseUtil;
import java.util.Random;

final class SmoothingRegression {
    private SmoothingRegression() {}

    static void check() {
        var random = new Random(0xCF117E);
        int cases = 0;
        for (float radius : new float[]{-2.1F, -1.0F, -0.0F, 0.5F, 1.0F, 1.8F, 2.0F,
            2.828427F, 4.25F, 10.0F, 15.75F, 16.0F, Float.NaN, Float.POSITIVE_INFINITY}) {
            for (int iterations : new int[]{0, 1, 3}) {
                for (int width : new int[]{7, 21, 39}) {
                    float rate = random.nextFloat();
                    Grid expected = new Grid(width);
                    Grid actual = new Grid(width);
                    for (int i = 0; i < expected.cells.length; i++) {
                        if (random.nextInt(9) == 0) {
                            expected.cells[i] = new AbsentCell();
                            actual.cells[i] = new AbsentCell();
                        } else {
                            Cell cell = expected.cells[i] = new Cell();
                            cell.height = switch (random.nextInt(35)) {
                                case 0 -> -0.0F;
                                case 1 -> Float.POSITIVE_INFINITY;
                                case 2 -> Float.NaN;
                                default -> random.nextFloat();
                            };
                            cell.erosionMask = random.nextInt(7) == 0;
                            cell.terrainRegionEdge = random.nextFloat();
                            cell.riverMask = random.nextFloat();
                            actual.cells[i] = new Cell();
                            actual.cells[i].copyFrom(cell);
                        }
                    }
                    Modifier modifier = Modifier.range(0.1F, 0.8F).invert();
                    oldSmoothing(expected, radius, rate, modifier, iterations);
                    new Smoothing(radius, rate, modifier).apply(actual, 0, 0, iterations);
                    for (int i = 0; i < expected.cells.length; i++) {
                        if (Float.floatToIntBits(expected.cells[i].height) != Float.floatToIntBits(actual.cells[i].height)) {
                            throw new AssertionError("Smoothing result differs: radius=" + radius
                                + ", iterations=" + iterations + ", width=" + width + ", cell=" + i);
                        }
                    }
                    cases++;
                }
            }
        }
        System.out.printf("Matched original terrain smoothing in %,d grids (in-place order, borders and masks).%n", cases);
    }

    private static void oldSmoothing(Grid map, float r, float rate, Modifier modifier, int iterations) {
        while (iterations-- > 0) {
            int radius = NoiseUtil.round(r + 0.5F);
            float radiusSq = r * r;
            int max = map.getBlockSize().total() - radius;
            for (int z = radius; z < max; ++z) {
                for (int x = radius; x < max; ++x) {
                    Cell cell = map.getCellRaw(x, z);
                    if (cell.erosionMask) continue;
                    float total = 0.0F;
                    float weights = 0.0F;
                    for (int dz = -radius; dz <= radius; ++dz) {
                        for (int dx = -radius; dx <= radius; ++dx) {
                            float dist2 = (float) (dx * dx + dz * dz);
                            if (dist2 <= radiusSq) {
                                Cell neighbour = map.getCellRaw(x + dx, z + dz);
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
                        cell.height -= modifier.modify(cell, dif * rate);
                    }
                }
            }
        }
    }

    private static final class AbsentCell extends Cell {
        @Override
        public boolean isAbsent() { return true; }
    }

    private static final class Grid implements Filterable {
        private final Size size;
        private final Cell[] cells;

        private Grid(int width) {
            size = Size.make(width, 0);
            cells = new Cell[size.arraySize()];
        }

        public int getBlockX() { return 0; }
        public int getBlockZ() { return 0; }
        public Size getBlockSize() { return size; }
        public Cell[] getBacking() { return cells; }
        public Cell getCellRaw(int x, int z) {
            int index = size.indexOf(x, z);
            return index < 0 || index >= cells.length ? Cell.empty() : cells[index];
        }
    }
}
