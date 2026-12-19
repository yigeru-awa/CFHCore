package com.onehumanawa.cfhcore.content.precision.analysis;

import java.io.IOException;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Exercise the irreversible disk transitions without a client or a running world. */
public final class AnalysisRegression {
	private AnalysisRegression() {}

	public static void main(String[] args) throws IOException {
		PrecisionAssetsRegression.check();
		checkSavedDisks();
		for (var metal : Metal.values()) {
			checkPair(new MaterialSample(metal, false), new MaterialSample(metal, true));
			checkPair(new MaterialSample(metal, true), new MaterialSample(metal, false));
		}
		System.out.println("PASS: scan records, trace production, disk variants and archive inputs");
	}

	/** Load records written before the catalogue was extracted, including the irregular golden sheet ID. */
	private static void checkSavedDisks() {
		var tag = new CompoundTag();
		tag.putString("A", "minecraft:gold_ingot");
		tag.putString("B", "create:golden_sheet");
		tag.putBoolean("decoded", true);
		tag.putBoolean("compared", true);
		tag.putString("other", "keep");
		var disk = new AnalysisRecords(tag);
		if (!disk.isDecoded() || !disk.isCompared() || !disk.isFull()
				|| !new AnalysisReport(disk.sample("A"), disk.sample("B")).verified()) {
			throw new AssertionError("Existing gold disk was not decoded correctly");
		}
		if (new AnalysisReport(disk.sample("A"), disk.sample("A")).verified()
				|| new AnalysisReport(disk.sample("A"), MaterialSample.find("create:iron_sheet")).verified()) {
			throw new AssertionError("Verification accepted an unchanged form or different metal");
		}
		tag.remove("B");
		disk.append(disk.counterpart());
		if (disk.isDecoded() || disk.isCompared() || !tag.getString("other").equals("keep")
				|| !tag.getString("B").equals("create:golden_sheet")) {
			throw new AssertionError("Scan did not invalidate only the previous analysis");
		}
		if (MaterialSample.find("create:gold_sheet") != null || MaterialSample.find("") != null) {
			throw new AssertionError("Unknown measurements became restorable");
		}
	}

	private static void checkPair(MaterialSample first, MaterialSample second) {
		var tag = new CompoundTag();
		var disk = new AnalysisRecords(tag);
		if (disk.needsConfirmation(first) || !"A".equals(disk.append(first))) {
			throw new AssertionError("First scan should be immediate");
		}
		var other = first.metal() == Metal.IRON ? Metal.COPPER : Metal.IRON;
		if (!disk.needsConfirmation(first) || !disk.needsConfirmation(new MaterialSample(other, second.rolled()))
				|| disk.needsConfirmation(second) || disk.isFull() || !first.equals(disk.sample("A"))) {
			throw new AssertionError("Unexpected confirmation policy for " + first);
		}
		if (!"B".equals(disk.append(second)) || !disk.isFull() || !second.equals(disk.sample("B"))) {
			throw new AssertionError("Lost second sample");
		}
		checkDevice(disk, "data_reader");
		disk.markDecoded();
		checkDevice(disk, "data_comparator");
		disk.markCompared();
		checkDevice(new AnalysisRecords(tag.copy()), "data_terminal");
		try {
			disk.append(first);
			throw new AssertionError("Overwrote a full disk");
		} catch (IllegalStateException expected) {
			if (!second.equals(disk.sample("B")) || !disk.isCompared()) {
				throw new AssertionError("Rejected scan changed the disk");
			}
		}
	}

	private static void checkDevice(AnalysisRecords disk, String device) {
		var hint = (TranslatableContents) AnalysisReport.hint(disk).getContents();
		if (!Component.translatable("item.cfhcore." + device).equals(hint.getArgs()[0])) {
			throw new AssertionError("Expected " + device);
		}
	}
}
