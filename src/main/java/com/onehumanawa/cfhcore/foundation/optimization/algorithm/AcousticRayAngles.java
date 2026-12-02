package com.onehumanawa.cfhcore.foundation.optimization.algorithm;

/** Immutable lookup tables for the supported sound ray counts (8–64). */
public final class AcousticRayAngles {
    private static final int MIN = 8;
    private static final int MAX = 64;
    private static final int STRIDE = 3;
    private static final float GOLDEN_ANGLE = 10.166408F;
    private static final double[][] LATITUDES = buildLatitudes();
    private static final double[] LONGITUDES = buildLongitudes();

    private AcousticRayAngles() {}

    public static boolean supports(int count, int ray) {
        return count >= MIN && count <= MAX && ray >= 0 && ray < count;
    }

    public static double asinLatitude(int count, int ray) {
        return LATITUDES[count - MIN][ray * STRIDE];
    }

    public static double cosLatitude(int count, int ray) {
        return LATITUDES[count - MIN][ray * STRIDE + 1];
    }

    public static double sinLatitude(int count, int ray) {
        return LATITUDES[count - MIN][ray * STRIDE + 2];
    }

    public static double cosLongitude(int ray) {
        return LONGITUDES[ray * 2];
    }

    public static double sinLongitude(int ray) {
        return LONGITUDES[ray * 2 + 1];
    }

    private static double[][] buildLatitudes() {
        double[][] table = new double[MAX - MIN + 1][];
        for (int count = MIN; count <= MAX; count++) {
            double[] row = table[count - MIN] = new double[count * STRIDE];
            for (int ray = 0; ray < count; ray++) {
                float ratio = (float) ray / (float) count;
                double asin = Math.asin(ratio * 2.0F - 1.0F);
                // The sound mod rounds the latitude to float before evaluating sin/cos.
                float latitude = (float) asin;
                int offset = ray * STRIDE;
                row[offset] = asin;
                row[offset + 1] = Math.cos(latitude);
                row[offset + 2] = Math.sin(latitude);
            }
        }
        return table;
    }

    private static double[] buildLongitudes() {
        double[] table = new double[MAX * 2];
        for (int ray = 0; ray < MAX; ray++) {
            float longitude = GOLDEN_ANGLE * (float) ray * 1.0F;
            table[ray * 2] = Math.cos(longitude);
            table[ray * 2 + 1] = Math.sin(longitude);
        }
        return table;
    }
}
