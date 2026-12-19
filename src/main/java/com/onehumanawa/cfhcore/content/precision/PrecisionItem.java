package com.onehumanawa.cfhcore.content.precision;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.net.AnalysisNetwork;

import com.onehumanawa.cfhcore.content.slate.quests.api.QuestsApi;

/** A disk stores two catalogue references, never a stack or a restorable copy of its components. */
public final class PrecisionItem extends Item {
	public enum Device {
		PRECISION_GAUGE, PRECISION_SCANNER, DATA_DISK, DATA_READER, DATA_COMPARATOR, DATA_TERMINAL
	}

	private record Sample(String metal, String density, boolean rolled) {
		Component name() {
			return message(rolled ? "sheet" : "ingot", message(metal));
		}

		Component row(String slot) {
			return message("row", slot, name(), density, message(rolled ? "rolled" : "cast"));
		}
	}

	// Reference densities in g/cm^3. Brass uses the campaign alloy.
	private static final Map<String, Sample> SAMPLES = Map.of(
		"minecraft:iron_ingot", new Sample("iron", "7.87", false),
		"create:iron_sheet", new Sample("iron", "7.87", true),
		"minecraft:copper_ingot", new Sample("copper", "8.96", false),
		"create:copper_sheet", new Sample("copper", "8.96", true),
		"minecraft:gold_ingot", new Sample("gold", "19.32", false),
		"create:golden_sheet", new Sample("gold", "19.32", true),
		"create:brass_ingot", new Sample("brass", "8.50", false),
		"create:brass_sheet", new Sample("brass", "8.50", true)
	);
	private final Device device;

	public PrecisionItem(Properties properties, Device device) {
		super(properties.stacksTo(1));
		this.device = device;
	}

	private static Component message(String key, Object... args) {
		return Component.translatable("cfhcore.precision." + key, args);
	}

	private static CompoundTag records(ItemStack disk) {
		return disk.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound("cfh_analysis");
	}

	private static void save(ItemStack disk, CompoundTag data) {
		CustomData.update(DataComponents.CUSTOM_DATA, disk, tag -> tag.put("cfh_analysis", data));
	}

	private static boolean isDisk(ItemStack stack) {
		return stack.getItem() instanceof PrecisionItem item && item.device == Device.DATA_DISK;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(message("hint." + device.name().toLowerCase(Locale.ROOT)));
		if (device == Device.DATA_DISK) {
			var data = records(stack);
			for (String slot : List.of("A", "B")) {
				var sample = SAMPLES.get(data.getString(slot));
				lines.add(message("slot", slot, sample == null ? message("empty") : sample.name()));
			}
		}
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		var stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND || device == Device.DATA_DISK) {
			return InteractionResultHolder.pass(stack);
		}
		if (player instanceof ServerPlayer server) {
			var result = operate(server);
			if (result != null) {
				server.displayClientMessage(result, false);
			}
			player.getCooldowns().addCooldown(this, 12);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	private Component operate(ServerPlayer player) {
		var input = player.getOffhandItem();
		if (device == Device.PRECISION_GAUGE || device == Device.PRECISION_SCANNER) {
			String id = BuiltInRegistries.ITEM.getKey(input.getItem()).toString();
			var sample = SAMPLES.get(id);
			if (sample == null) {
				return message("sample");
			}
			if (device == Device.PRECISION_GAUGE) {
				if (!charge(player)) {
					return message("power");
				}
				signal(player, "measure");
				return message("density", sample.name(), sample.density);
			}
			for (var stack : player.getInventory().items) {
				if (isDisk(stack) && !records(stack).contains("B")) {
					var data = records(stack);
					if (!charge(player)) {
						return message("power");
					}
					String slot = data.contains("A") ? "B" : "A";
					data.putString(slot, id);
					data.remove("decoded");
					data.remove("compared");
					save(stack, data);
					if (slot.equals("B")) {
						signal(player, "scan");
					}
					return message("saved", slot, sample.name());
				}
			}
			return message("full");
		}
		if (device == Device.DATA_TERMINAL
				&& BuiltInRegistries.ITEM.getKey(input.getItem()).equals(CFHCore.location("reference_archive"))) {
			if (!charge(player)) {
				return message("power");
			}
			signal(player, "archive");
			AnalysisNetwork.show(player, message("archive"));
			return null;
		}
		if (!isDisk(input)) {
			return message("disk");
		}
		var data = records(input);
		var a = SAMPLES.get(data.getString("A"));
		var b = SAMPLES.get(data.getString("B"));
		if (a == null || b == null) {
			return message("missing");
		}
		if (device != Device.DATA_READER && !data.getBoolean("decoded")) {
			return message("decode");
		}
		if (device == Device.DATA_TERMINAL && !data.getBoolean("compared")) {
			return message("compare");
		}
		if (!charge(player)) {
			return message("power");
		}
		if (device == Device.DATA_READER) {
			data.putBoolean("decoded", true);
			save(input, data);
			signal(player, "decode");
			return Component.empty().append(a.row("A")).append("\n").append(b.row("B"));
		}
		boolean same = a.metal.equals(b.metal);
		boolean changed = a.rolled != b.rolled;
		var delta = message("delta", message(same ? "same" : "different"), message(changed ? "different" : "same"));
		if (device == Device.DATA_COMPARATOR) {
			data.putBoolean("compared", true);
			save(input, data);
			signal(player, "compare");
			return delta;
		}
		if (same && changed) {
			signal(player, "verify");
		}
		AnalysisNetwork.show(player, Component.empty().append(a.row("A")).append("\n\n").append(b.row("B"))
			.append("\n\n").append(delta).append("\n\n").append(message(same && changed ? "verified" : "retry")));
		return null;
	}

	private static boolean charge(ServerPlayer player) {
		for (var stack : player.getInventory().items) {
			if (stack.is(Items.REDSTONE)) {
				stack.shrink(1);
				return true;
			}
		}
		return false;
	}

	private static void signal(ServerPlayer player, String action) {
		QuestsApi.progress(player, CFHCore.location("precision/" + action).toString(), 1L);
	}
}
