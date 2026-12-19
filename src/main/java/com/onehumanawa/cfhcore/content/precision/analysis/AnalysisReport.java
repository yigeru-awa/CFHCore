package com.onehumanawa.cfhcore.content.precision.analysis;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Both the reader and the terminal describe the same two measurements, in scan order. */
record AnalysisReport(MaterialSample first, MaterialSample second) {
	static MutableComponent message(String key, Object... args) {
		return Component.translatable("cfhcore.precision." + key, args);
	}

	static Component name(MaterialSample sample) {
		return message(sample.rolled() ? "sheet" : "ingot", message(sample.metal().getSerializedName()));
	}

	static Component slot(AnalysisRecords disk, String slot) {
		var sample = disk.sample(slot);
		return message("slot", slot, sample == null ? message("empty") : name(sample));
	}

	static MutableComponent hint(AnalysisRecords disk) {
		if (!disk.isFull()) {
			var expected = disk.counterpart();
			return expected == null ? message("first") : message("next", name(expected));
		}
		String device = !disk.isDecoded() ? "data_reader" : !disk.isCompared() ? "data_comparator" : "data_terminal";
		return message("use", Component.translatable("item.cfhcore." + device));
	}

	private static Component row(String slot, MaterialSample sample) {
		return message("row", slot, name(sample), sample.metal().density, message(sample.rolled() ? "rolled" : "cast"));
	}

	private boolean sameMetal() {
		return first.metal() == second.metal();
	}

	private boolean changedForm() {
		return first.rolled() != second.rolled();
	}

	boolean verified() {
		return sameMetal() && changedForm();
	}

	MutableComponent rows(String separator) {
		return Component.empty().append(row("A", first)).append(separator).append(row("B", second));
	}

	Component comparison() {
		return message("delta", message(sameMetal() ? "same" : "different"),
			message(changedForm() ? "different" : "same"));
	}

	Component full() {
		return rows("\n\n").append("\n\n").append(comparison())
			.append("\n\n").append(message(verified() ? "verified" : "retry"));
	}
}
