package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import java.util.ArrayList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.onehumanawa.cfhcore.foundation.optimization.algorithm.PipeFrontier;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.fluids.FluidPropagator", remap = false)
abstract class FluidPropagationMixin {
	/** Redirect the two local ArrayList queue allocations in propagation and reset traversals. */
	@Redirect(method = {
			"propagateChangedPipe(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;"
				+ "Lnet/minecraft/world/level/block/state/BlockState;)V",
			"resetAffectedFluidNetworks(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
				+ "Lnet/minecraft/core/Direction;)V"
	}, at = @At(value = "NEW", target = "()Ljava/util/ArrayList;"), require = 2, allow = 2)
	private static ArrayList<?> cfhcore$allocateFifo() {
		return new PipeFrontier<>();
	}
}
