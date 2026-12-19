package com.onehumanawa.cfhcore.content.precision.analysis;

import java.util.HashMap;
import java.util.Map;

/** A measured form of a metal. The disk stores its original registry ID, never an item stack. */
record MaterialSample(Metal metal, boolean rolled) {
	private static final Map<String, MaterialSample> SAMPLES = catalogue();

	private static Map<String, MaterialSample> catalogue() {
		var samples = new HashMap<String, MaterialSample>();
		for (var metal : Metal.values()) {
			samples.put(metal.ingot, new MaterialSample(metal, false));
			samples.put(metal.sheet, new MaterialSample(metal, true));
		}
		return Map.copyOf(samples);
	}

	static MaterialSample find(String itemId) {
		return SAMPLES.get(itemId);
	}

	String itemId() {
		return rolled ? metal.sheet : metal.ingot;
	}

	MaterialSample counterpart() {
		return find(rolled ? metal.ingot : metal.sheet);
	}
}
