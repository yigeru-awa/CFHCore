package com.onehumanawa.cfhcore.content.burner;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.onehumanawa.cfhcore.CFHAllBlocks;

import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes.BlazeBurnerPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;

/** Deposit-only arm destination. Create uses BlazeBurnerPoint to recognize automatic fueling. */
public final class BurnerArmType extends ArmInteractionPointType {
	@Override
	public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
		return CFHAllBlocks.BURNER.has(state);
	}

	@Override
	public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
		return new Point(this, level, pos, state);
	}

	private static final class Point extends BlazeBurnerPoint {
		Point(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
			super(type, level, pos, state);
		}

		@Override
		public ItemStack insert(ArmBlockEntity arm, ItemStack stack, boolean simulate) {
			if (!(level.getBlockEntity(pos) instanceof BurnerBlockEntity burner) || !burner.feed(stack, false, simulate)) {
				return stack;
			}
			ItemStack left = stack.copyWithCount(stack.getCount() - 1);
			if (simulate) {
				return left;
			}
			ItemStack container = BurnerBlockEntity.remainder(stack);
			if (left.isEmpty()) {
				return container;
			}
			if (!container.isEmpty()) {
				Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), container);
			}
			return left;
		}
	}
}
