package com.onehumanawa.cfhcore.compat.iris.client;

import java.util.Arrays;

import com.google.common.collect.ImmutableList;

/** Exercise the history handoff without a GL context or Iris on the build classpath. */
public final class IrisHistoryRegression {
	private record Copy(int cfhcore$target) implements IrisHistory.Copy {}

	private static final class Pair implements IrisHistory.Pair {
		private int write;

		Pair(int first) {
			write = first;
		}

		@Override
		public int cfhcore$rotate() {
			write ^= 1;
			return write;
		}
	}

	public static void main(String[] args) {
		var history = new IrisHistory();
		var copies = ImmutableList.of(new Copy(1), new Copy(2), new Copy(4), new Copy(7));
		int[] reflections = new int[2];
		int[] taa = new int[2];
		IrisHistory.Framebuffer reflectionPass = (slot, texture) -> reflections[slot] = texture;
		int[] layout = {7, 1};
		history.record(layout, 0, new Pair(70), reflectionPass);
		history.record(layout, 1, new Pair(10), reflectionPass);
		if (history.remainingCopies(copies) != copies) {
			throw new AssertionError("An incomplete framebuffer set must keep every copy");
		}
		IrisHistory.Framebuffer taaPass = (slot, texture) -> taa[slot] = texture;
		history.record(new int[]{3, 2}, 1, new Pair(20), taaPass);
		if (!history.remainingCopies(copies).equals(ImmutableList.of(new Copy(4)))) {
			throw new AssertionError("The shared terrain buffer must retain the Iris copy");
		}
		history.rotate();
		if (!Arrays.equals(reflections, new int[]{71, 11}) || !Arrays.equals(taa, new int[]{0, 21})) {
			throw new AssertionError("Wrong attachment order");
		}
		int[] resized = new int[2];
		IrisHistory.Framebuffer resizedPass = (slot, texture) -> resized[slot] = texture;
		history.record(new int[]{3, 2}, 1, new Pair(32), resizedPass);
		history.rotate();
		if (!Arrays.equals(reflections, new int[]{70, 10}) || resized[1] != 33 || taa[1] != 21) {
			throw new AssertionError("Stale framebuffer after resize");
		}
		System.out.println("PASS Iris history fallback, slot rotation and framebuffer replacement");
	}
}
