package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import com.onehumanawa.cfhcore.foundation.optimization.algorithm.BeltPositions;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;

@Mixin(value = BeltInventory.class, remap = false)
abstract class BeltInventoryMixin implements BeltPositions {
	@Unique private BlockState cfhcore$state;
	@Unique private BlockPos cfhcore$origin;
	@Unique private BlockPos[] cfhcore$segments;

	@Override
	public BlockPos cfhcore$segment(BeltBlockEntity controller, int offset) {
		int length = controller.beltLength;
		// Custom controllers may override getBeltFacing(). Never retain oversized or synthetic belts.
		if (controller.getClass() != BeltBlockEntity.class || length < 1 || length > 128
				|| offset < -1 || offset > length) {
			return BeltHelper.getPositionForOffset(controller, offset);
		}
		BlockState state = controller.getBlockState();
		BlockPos origin = controller.getBlockPos();
		if (cfhcore$segments == null || cfhcore$state != state || cfhcore$origin != origin
				|| cfhcore$segments.length != length + 2) {
			cfhcore$state = state;
			cfhcore$origin = origin;
			cfhcore$segments = new BlockPos[length + 2];
		}
		int index = offset + 1;
		BlockPos pos = cfhcore$segments[index];
		if (pos == null) {
			pos = BeltHelper.getPositionForOffset(controller, offset);
			cfhcore$segments[index] = pos;
		}
		return pos;
	}

	/**
	 * Redirect getPositionForOffset in tick, handleBeltProcessingAndCheckIfRemoved, getBeltProcessingAtSegment,
	 * getTransportedItemStackHandlerAtSegment and resolveEnding. All world and behaviour reads stay live.
	 */
	@Redirect(method = { "tick", "handleBeltProcessingAndCheckIfRemoved", "getBeltProcessingAtSegment",
			"getTransportedItemStackHandlerAtSegment", "resolveEnding" },
			at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltHelper;"
					+ "getPositionForOffset(Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity;I)"
					+ "Lnet/minecraft/core/BlockPos;"), require = 5, allow = 5)
	private BlockPos cfhcore$processingPosition(BeltBlockEntity controller, int offset) {
		return cfhcore$segment(controller, offset);
	}
}
