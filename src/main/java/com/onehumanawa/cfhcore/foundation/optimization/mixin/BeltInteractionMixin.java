package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.core.BlockPos;

import com.onehumanawa.cfhcore.foundation.optimization.algorithm.BeltPositions;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.BeltCrusherInteractionHandler;
import com.simibubi.create.content.kinetics.belt.transport.BeltFunnelInteractionHandler;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;

@Mixin(value = { BeltFunnelInteractionHandler.class, BeltCrusherInteractionHandler.class }, remap = false)
abstract class BeltInteractionMixin {
	/** Redirect the single getPositionForOffset call in each of checkForFunnels and checkForCrushers. */
	@Redirect(method = { "checkForFunnels", "checkForCrushers" },
			at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltHelper;"
					+ "getPositionForOffset(Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity;I)"
					+ "Lnet/minecraft/core/BlockPos;"), require = 1, allow = 1)
	private static BlockPos cfhcore$interactionPosition(BeltBlockEntity controller, int offset,
			BeltInventory inventory, TransportedItemStack stack, float nextOffset) {
		return BeltPositions.lookup(inventory, controller, offset);
	}
}
