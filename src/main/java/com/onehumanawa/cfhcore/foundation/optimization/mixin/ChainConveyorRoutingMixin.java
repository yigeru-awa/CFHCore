package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;

import com.onehumanawa.cfhcore.foundation.optimization.algorithm.ChainRouteBatch;

import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRoutingTable;

@Mixin(value = ChainConveyorRoutingTable.class, remap = false)
abstract class ChainConveyorRoutingMixin {
	/** At advertiseTo HEAD, cancel only when the batch merge handled this pair of tables. */
	@Inject(method = "advertiseTo(Lnet/minecraft/core/BlockPos;"
		+ "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorRoutingTable;)V",
			at = @At("HEAD"), cancellable = true, require = 1)
	private void cfhcore$batchAdvertisement(BlockPos connection, ChainConveyorRoutingTable destination, CallbackInfo ci) {
		if (destination != null
				&& ChainRouteBatch.advertise((ChainConveyorRoutingTable) (Object) this, destination, connection)) {
			ci.cancel();
		}
	}
}
