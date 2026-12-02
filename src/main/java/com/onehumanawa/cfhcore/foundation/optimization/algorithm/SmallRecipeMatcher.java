package com.onehumanawa.cfhcore.foundation.optimization.algorithm;

import java.util.List;
import java.util.function.Predicate;

/** Small unordered recipe matching with six packed rows and a packed assignment. */
public final class SmallRecipeMatcher {
    public static final int MAX_INPUTS = 6;
    private static final int ROW_MASK = (1 << MAX_INPUTS) - 1;
    private static final int NO_MATCH = -1;

    private SmallRecipeMatcher() {}

    /** Called only for equally sized input and predicate lists of at most six entries. */
    public static <T> int[] findMatches(List<T> inputs, List<? extends Predicate<T>> tests) {
        int size = inputs.size();
        int all = (1 << size) - 1;
        long rows = 0L;
        int usedInputs = 0;
        int usedTests = 0;
        int assignment = 0;

        for (int test = 0; test < size; test++) {
            Predicate<T> predicate = tests.get(test);
            int choices = 0;
            for (int available = all & ~usedInputs; available != 0; available &= available - 1) {
                int input = Integer.numberOfTrailingZeros(available);
                if (predicate.test(inputs.get(input))) {
                    choices |= 1 << input;
                }
            }
            if (choices == 0) {
                return null;
            }
            rows |= (long) choices << (test * MAX_INPUTS);
            if ((choices & (choices - 1)) != 0) {
                continue;
            }

            // Claim forced pairs in the same FIFO order as NeoForge. Do not
            // call custom ingredients for an input that has already been claimed.
            int queue = test;
            int queueSize = 1;
            while (queueSize != 0) {
                int forcedTest = queue & 7;
                queue >>>= 3;
                queueSize--;
                int forced = row(rows, forcedTest) & ~usedInputs;
                int input = Integer.numberOfTrailingZeros(forced);
                usedInputs |= forced;
                usedTests |= 1 << forcedTest;
                assignment |= forcedTest << (input * 3);

                int pending = ((1 << (test + 1)) - 1) & ~usedTests;
                for (; pending != 0; pending &= pending - 1) {
                    int other = Integer.numberOfTrailingZeros(pending);
                    int otherRow = row(rows, other);
                    if ((otherRow & forced) != 0) {
                        int remaining = otherRow & ~usedInputs;
                        if (remaining == 0) {
                            return null;
                        }
                        if ((remaining & (remaining - 1)) == 0) {
                            queue |= other << (queueSize * 3);
                            queueSize++;
                        }
                    }
                }
            }
        }

        assignment = finish(rows, all & ~usedTests, usedInputs, assignment);
        if (assignment == NO_MATCH) {
            return null;
        }
        int[] result = new int[size];
        for (int input = 0; input < size; input++) {
            result[input] = (assignment >>> (input * 3)) & 7;
        }
        return result;
    }

    private static int row(long rows, int test) {
        return (int) (rows >>> (test * MAX_INPUTS)) & ROW_MASK;
    }

    private static int finish(long rows, int remainingTests, int usedInputs, int assignment) {
        if (remainingTests == 0) {
            return assignment;
        }
        int test = Integer.numberOfTrailingZeros(remainingTests);
        int rest = remainingTests & (remainingTests - 1);
        for (int options = row(rows, test) & ~usedInputs; options != 0; options &= options - 1) {
            int input = Integer.numberOfTrailingZeros(options);
            int result = finish(rows, rest, usedInputs | (1 << input), assignment | (test << (input * 3)));
            if (result != NO_MATCH) {
                return result;
            }
        }
        return NO_MATCH;
    }
}
