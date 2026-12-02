package com.onehumanawa.cfhcore.foundation.optimization;

import com.onehumanawa.cfhcore.foundation.optimization.algorithm.AcousticRayAngles;
import com.onehumanawa.cfhcore.foundation.optimization.algorithm.SmallRecipeMatcher;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import net.neoforged.neoforge.common.util.RecipeMatcher;

public final class OptimizationRegression {
    public static void main(String[] args) {
        int comparisons = 0;
        for (int size = 0; size <= 4; size++) {
            for (int pattern = 0; pattern < (1 << (size * size)); pattern++) {
                compareRecipe(size, pattern);
                comparisons++;
            }
        }
        Random random = new Random(0xcff1);
        for (int size = 5; size <= 6; size++) {
            for (int pass = 0; pass < 20_000; pass++) {
                compareRecipe(size, random.nextLong());
                comparisons++;
            }
        }
        for (int count = 8; count <= 64; count++) {
            for (int ray = 0; ray < count; ray++) {
                float longitude = 10.166408F * (float) ray * 1.0F;
                double asin = Math.asin((float) ray / count * 2.0F - 1.0F);
                float latitude = (float) asin;
                checkEqual(asin, AcousticRayAngles.asinLatitude(count, ray));
                checkEqual(Math.cos(latitude), AcousticRayAngles.cosLatitude(count, ray));
                checkEqual(Math.sin(latitude), AcousticRayAngles.sinLatitude(count, ray));
                checkEqual(Math.cos(longitude), AcousticRayAngles.cosLongitude(ray));
                checkEqual(Math.sin(longitude), AcousticRayAngles.sinLongitude(ray));
            }
        }
        if (AcousticRayAngles.supports(7, 0) || AcousticRayAngles.supports(65, 0)
            || AcousticRayAngles.supports(8, -1) || AcousticRayAngles.supports(8, 8)) {
            throw new AssertionError("Invalid acoustic indexes reported as supported");
        }
        System.out.printf("Matched upstream results and predicate call order in %,d recipe cases; checked every supported sound ray direction.%n", comparisons);
        SmoothingRegression.check();
    }

    private static void compareRecipe(int size, long pattern) {
        List<Integer> inputs = new ArrayList<>(size);
        List<Predicate<Integer>> tests = new ArrayList<>(size);
        List<Integer> trace = new ArrayList<>(size * size);
        for (int row = 0; row < size; row++) {
            int test = row;
            inputs.add(row);
            tests.add(input -> {
                trace.add(test * size + input);
                return (pattern & (1L << (test * size + input))) != 0;
            });
        }
        int[] expected = RecipeMatcher.findMatches(inputs, tests);
        List<Integer> expectedTrace = List.copyOf(trace);
        trace.clear();
        int[] actual = SmallRecipeMatcher.findMatches(inputs, tests);
        if (!Arrays.equals(expected, actual) || !trace.equals(expectedTrace)) {
            throw new AssertionError("Recipe mismatch: size=" + size + ", matrix=" + Long.toHexString(pattern));
        }
    }

    private static void checkEqual(double expected, double actual) {
        if (Double.doubleToLongBits(expected) != Double.doubleToLongBits(actual)) {
            throw new AssertionError("Different acoustic angle: " + expected + " != " + actual);
        }
    }
}
