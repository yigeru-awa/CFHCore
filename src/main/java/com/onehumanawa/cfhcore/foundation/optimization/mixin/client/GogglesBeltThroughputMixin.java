package com.onehumanawa.cfhcore.foundation.optimization.mixin.client;

import java.util.Deque;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep the existing sample window and smoothing, but do not rescan the window each tick. */
@Pseudo
@Mixin(targets = "io.github.forgestove.create_cyber_goggles.content.factoryPanel.BeltThroughput", remap = false)
abstract class GogglesBeltThroughputMixin {
	@Shadow @Final private Deque<Integer> history;
	@Shadow private double rate;
	@Shadow private int lastTotalItems;
	@Unique private long cfhcore$sampleSum;

	/** At tick HEAD, cancel after updating the running sum and applying the original smoothing. */
	@Inject(method = "tick(I)V", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
	private void cfhcore$updateRate(int totalItems, CallbackInfo ci) {
		int passed = Math.max(0, lastTotalItems - totalItems);
		lastTotalItems = totalItems;
		history.addLast(passed);
		cfhcore$sampleSum += passed;
		if (history.size() > 60) {
			cfhcore$sampleSum -= history.pollFirst();
		}
		// IntStream.average() also uses a long sum and double division, in that order.
		rate = (rate + ((double) cfhcore$sampleSum / history.size()) * 20.0) / 2.0;
		ci.cancel();
	}
}
