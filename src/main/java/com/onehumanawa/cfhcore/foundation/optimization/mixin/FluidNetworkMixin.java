package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.simibubi.create.content.fluids.FluidNetwork;

@Mixin(value = FluidNetwork.class, remap = false)
abstract class FluidNetworkMixin {
	@Shadow List<?> targets;

	/** In tick, the simulation ledger has at most one handler per target in a normal pass. */
	@Redirect(method = "tick()V", at = @At(value = "NEW", target = "()Ljava/util/IdentityHashMap;"),
			require = 1, allow = 1)
	private IdentityHashMap<?, ?> cfhcore$fillLedger() {
		// Retain identity comparisons, growth and duplicate-target accounting. This map is never iterated.
		return new IdentityHashMap<>(Math.min(targets.size(), 21));
	}

	/** Redirect only tick's first list iterator. Established networks usually have no queued faces. */
	@Redirect(method = "tick()V", at = @At(value = "INVOKE", ordinal = 0,
			target = "Ljava/util/List;iterator()Ljava/util/Iterator;"), require = 1, allow = 1)
	private Iterator<?> cfhcore$queuedFaces(List<?> queued) {
		return queued.isEmpty() ? Collections.emptyIterator() : queued.iterator();
	}

	/** At tick's frontier iterator, keep the original mutable iterator until propagation finishes. */
	@Redirect(method = "tick()V", at = @At(value = "INVOKE",
			target = "Ljava/util/Set;iterator()Ljava/util/Iterator;"), require = 1, allow = 1)
	private Iterator<?> cfhcore$frontier(Set<?> frontier) {
		return frontier.isEmpty() ? Collections.emptyIterator() : frontier.iterator();
	}
}
