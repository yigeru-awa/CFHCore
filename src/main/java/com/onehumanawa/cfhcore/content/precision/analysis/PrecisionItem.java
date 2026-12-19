package com.onehumanawa.cfhcore.content.precision.analysis;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.slate.quests.api.QuestsApi;
import com.onehumanawa.cfhcore.net.AnalysisReportPayload;

import static com.onehumanawa.cfhcore.content.precision.analysis.AnalysisReport.message;
import static com.onehumanawa.cfhcore.content.precision.analysis.AnalysisReport.name;

/** Handheld instruments share the offhand input and charge one redstone per successful operation. */
public final class PrecisionItem extends Item {
	public enum Device {
		PRECISION_GAUGE, PRECISION_SCANNER, DATA_DISK, DATA_READER, DATA_COMPARATOR, DATA_TERMINAL
	}

	private static final ResourceLocation ARCHIVE = CFHCore.location("reference_archive");
	private final Device device;

	public PrecisionItem(Properties properties, Device device) {
		super(properties.stacksTo(1));
		this.device = device;
	}

	private static boolean isDisk(ItemStack stack) {
		return stack.getItem() instanceof PrecisionItem item && item.device == Device.DATA_DISK;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		if (device == Device.DATA_DISK) {
			var records = AnalysisRecords.read(stack);
			lines.add(AnalysisReport.slot(records, "A"));
			lines.add(AnalysisReport.slot(records, "B"));
			lines.add(AnalysisReport.hint(records).withStyle(ChatFormatting.AQUA));
		}
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		var stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND || device == Device.DATA_DISK) {
			return InteractionResultHolder.pass(stack);
		}
		if (player instanceof ServerPlayer server) {
			Component result = operate(server, player.getOffhandItem());
			if (result != null) {
				server.displayClientMessage(result, false);
			}
			player.getCooldowns().addCooldown(this, 12);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	private Component operate(ServerPlayer player, ItemStack input) {
		if (device == Device.PRECISION_GAUGE || device == Device.PRECISION_SCANNER) {
			var sample = MaterialSample.find(BuiltInRegistries.ITEM.getKey(input.getItem()).toString());
			if (sample == null) {
				return message("sample");
			}
			return device == Device.PRECISION_SCANNER ? scan(player, sample) : measure(player, sample);
		}
		if (device == Device.DATA_TERMINAL && ARCHIVE.equals(BuiltInRegistries.ITEM.getKey(input.getItem()))) {
			if (!charge(player)) {
				return message("power");
			}
			signal(player, "archive");
			AnalysisReportPayload.show(player, message("archive"));
			return null;
		}
		return isDisk(input) ? analyze(player, input) : message("disk");
	}

	private static Component measure(ServerPlayer player, MaterialSample sample) {
		if (!charge(player)) {
			return message("power");
		}
		signal(player, "measure");
		return message("density", name(sample), sample.metal().density);
	}

	private static Component scan(ServerPlayer player, MaterialSample sample) {
		for (var stack : player.getInventory().items) {
			if (!isDisk(stack)) {
				continue;
			}
			var records = AnalysisRecords.read(stack);
			if (records.isFull()) {
				continue;
			}
			if (records.needsConfirmation(sample) && !player.isShiftKeyDown()) {
				return message("confirm", name(records.counterpart()));
			}
			if (!charge(player)) {
				return message("power");
			}
			String slot = records.append(sample);
			records.save(stack);
			if (records.isFull()) {
				signal(player, "scan");
			}
			return message("saved", slot, name(sample)).append("  ").append(AnalysisReport.hint(records));
		}
		return message("full");
	}

	private Component analyze(ServerPlayer player, ItemStack disk) {
		var records = AnalysisRecords.read(disk);
		var first = records.sample("A");
		var second = records.sample("B");
		if (first == null || second == null) {
			return message("missing");
		}
		if (device != Device.DATA_READER && !records.isDecoded()) {
			return message("decode");
		}
		if (device == Device.DATA_TERMINAL && !records.isCompared()) {
			return message("compare");
		}
		if (!charge(player)) {
			return message("power");
		}
		var report = new AnalysisReport(first, second);
		if (device == Device.DATA_READER) {
			records.markDecoded();
			records.save(disk);
			signal(player, "decode");
			return report.rows("\n");
		}
		if (device == Device.DATA_COMPARATOR) {
			records.markCompared();
			records.save(disk);
			signal(player, "compare");
			return report.comparison();
		}
		if (report.verified()) {
			signal(player, "verify");
		}
		AnalysisReportPayload.show(player, report.full());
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
