package com.onehumanawa.cfhcore.content.precision;

import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;

/** One physical drive. Its reference material survives inventory, network and recipe transfers. */
public final class ReferenceDisk extends Item {
	public enum Metal implements StringRepresentable {
		IRON, COPPER, BRASS, GOLD;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public ReferenceDisk(Properties properties) {
		super(properties.component(CFHAllContentRegistries.REFERENCE_METAL, Metal.IRON));
	}

	public static Metal metal(ItemStack stack) {
		return stack.getOrDefault(CFHAllContentRegistries.REFERENCE_METAL, Metal.IRON);
	}

	public static ItemStack stack(Metal metal, int count) {
		ItemStack stack = CFHAllContentRegistries.REFERENCE_DISK.asStack(count);
		stack.set(CFHAllContentRegistries.REFERENCE_METAL, metal);
		return stack;
	}

	@Override
	public Component getName(ItemStack stack) {
		return Component.translatable(getDescriptionId() + "." + metal(stack).getSerializedName());
	}
}
