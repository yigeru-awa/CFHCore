package com.onehumanawa.cfhcore.foundation.optimization.algorithm;

import it.unimi.dsi.fastutil.longs.LongArraySet;
import net.minecraft.core.SectionPos;

/** Enumerates unique section keys directly, in the original X/Y/Z traversal order. */
public final class ContraptionLightSections {
    private static final int MAX_BATCH = 1 << 18;

    private ContraptionLightSections() {}

    public static LongArraySet collect(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        long width = (long) maxX - minX + 1;
        long height = (long) maxY - minY + 1;
        long depth = (long) maxZ - minZ + 1;
        if (width <= 0 || height <= 0 || depth <= 0
                || width > MAX_BATCH || height > MAX_BATCH || depth > MAX_BATCH) {
            return null;
        }
        long size = width * height * depth;
        // This cap is below the smallest SectionPos packing period (2^20 in Y).
        // Thus all keys in a handled box are distinct, even across a signed coordinate boundary.
        if (size > MAX_BATCH) {
            return null;
        }
        long[] sections = new long[(int) size];
        int index = 0;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                for (int z = 0; z < depth; z++) {
                    sections[index++] = SectionPos.asLong(minX + x, minY + y, minZ + z);
                }
            }
        }
        // Fastutil adopts the array without performing duplicate checks or copying.
        return new LongArraySet(sections);
    }
}
