package com.onehumanawa.cfhcore.content.precision.analysis;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Detached view of the two scan slots. Changes reach the disk only after a paid operation. */
final class AnalysisRecords {
	private static final String KEY = "cfh_analysis";
	private final CompoundTag data;

	AnalysisRecords(CompoundTag data) {
		this.data = data;
	}

	static AnalysisRecords read(ItemStack disk) {
		var customData = disk.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
		return new AnalysisRecords(customData.contains(KEY) ? customData.copyTag().getCompound(KEY) : new CompoundTag());
	}

	void save(ItemStack disk) {
		CustomData.update(DataComponents.CUSTOM_DATA, disk, tag -> tag.put(KEY, data));
	}

	MaterialSample sample(String slot) {
		return MaterialSample.find(data.getString(slot));
	}

	boolean isFull() {
		return data.contains("B");
	}

	MaterialSample counterpart() {
		var first = sample("A");
		return first == null ? null : first.counterpart();
	}

	// A non-matching experiment is valid, but filling the final slot is irreversible.
	boolean needsConfirmation(MaterialSample next) {
		var expected = counterpart();
		return expected != null && !expected.equals(next);
	}

	String append(MaterialSample sample) {
		if (isFull()) {
			throw new IllegalStateException("Both scan slots are occupied");
		}
		String slot = data.contains("A") ? "B" : "A";
		data.putString(slot, sample.itemId());
		data.remove("decoded");
		data.remove("compared");
		return slot;
	}

	boolean isDecoded() {
		return data.getBoolean("decoded");
	}

	void markDecoded() {
		data.putBoolean("decoded", true);
	}

	boolean isCompared() {
		return data.getBoolean("compared");
	}

	void markCompared() {
		data.putBoolean("compared", true);
	}
}
