package com.onehumanawa.cfhcore.content.precision.analysis;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/** Shared catalogue for the scanner, registered trace items and reference disks. */
public enum Metal implements StringRepresentable {
	IRON(0, "7.87", "minecraft:iron_ingot", "create:iron_sheet"),
	COPPER(1, "8.96", "minecraft:copper_ingot", "create:copper_sheet"),
	BRASS(2, "8.50", "create:brass_ingot", "create:brass_sheet"),
	GOLD(3, "19.32", "minecraft:gold_ingot", "create:golden_sheet");

	private final String id;
	private final int modelIndex;
	final String density;
	final String ingot;
	final String sheet;

	Metal(int modelIndex, String density, String ingot, String sheet) {
		this.id = name().toLowerCase(Locale.ROOT);
		this.modelIndex = modelIndex;
		this.density = density;
		this.ingot = ingot;
		this.sheet = sheet;
	}

	@Override
	public String getSerializedName() {
		return id;
	}

	/** The model predicate must remain stable if the catalogue is reordered. */
	public int modelIndex() {
		return modelIndex;
	}
}
