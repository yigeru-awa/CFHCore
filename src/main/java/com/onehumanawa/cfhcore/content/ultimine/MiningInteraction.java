package com.onehumanawa.cfhcore.content.ultimine;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Individual right-click operations still pass through the native tool and protection hooks. */
final class MiningInteraction {
	private static final List<ItemAbility> ABILITIES =
		List.of(ItemAbilities.AXE_STRIP, ItemAbilities.SHOVEL_FLATTEN, ItemAbilities.HOE_TILL);

	private MiningInteraction() {}

	static boolean harvest(ServerPlayer player, BlockPos pos, BlockPos origin, BlockState state) {
		BlockState planted;
		if (state.getBlock() instanceof CropBlock plant && plant.isMaxAge(state)) {
			planted = plant.getStateForAge(0);
		} else if (state.getBlock() instanceof CocoaBlock && state.getValue(CocoaBlock.AGE) == 2) {
			planted = state.setValue(CocoaBlock.AGE, 0);
		} else if (state.getBlock() instanceof SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE) >= 2) {
			planted = state.setValue(SweetBerryBushBlock.AGE, 1);
		} else {
			return false;
		}
		var level = player.serverLevel();
		if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled()
				|| level.getBlockState(pos) != state) {
			return false;
		}
		var drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), player, player.getMainHandItem());
		if (!level.setBlock(pos, planted, Block.UPDATE_ALL)) {
			return false;
		}
		boolean seed = !(state.getBlock() instanceof SweetBerryBushBlock);
		for (var stack : drops) {
			if (seed && Block.byItem(stack.getItem()) == state.getBlock()) {
				stack.shrink(1);
				seed = false;
			}
			Block.popResource(level, origin, stack);
		}
		return true;
	}

	static boolean useTool(ServerPlayer player, BlockPos pos, BlockPos origin, BlockState state, ItemStack tool) {
		var hit = top(pos);
		var context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
		if (!usable(context, state)) {
			return false;
		}
		if (!pos.equals(origin)) {
			var check = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player,
				InteractionHand.MAIN_HAND, pos, hit));
			if (check.isCanceled() || check.getUseItem() == TriState.FALSE || check.getUseBlock() == TriState.FALSE) {
				return false;
			}
		}
		// Protection callbacks can change the held stack. Let the native context observe the post-event hand.
		return tool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
	}

	private static BlockHitResult top(BlockPos pos) {
		return new BlockHitResult(Vec3.atBottomCenterOf(pos.above()), Direction.UP, pos, false);
	}

	static boolean usable(ServerPlayer player, BlockPos pos, BlockState state) {
		return usable(new UseOnContext(player, InteractionHand.MAIN_HAND, top(pos)), state);
	}

	private static boolean usable(UseOnContext context, BlockState state) {
		for (var ability : ABILITIES) {
			if (context.getItemInHand().canPerformAction(ability)
					&& state.getToolModifiedState(context, ability, true) != null) {
				return true;
			}
		}
		return false;
	}
}
