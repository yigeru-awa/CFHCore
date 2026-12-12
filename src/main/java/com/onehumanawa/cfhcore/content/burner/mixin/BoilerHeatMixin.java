package com.onehumanawa.cfhcore.content.burner.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.fluids.tank.BoilerHeaters;

@Mixin(value = BoilerHeaters.class, remap = false)
abstract class BoilerHeatMixin {
	/** At blazeBurner HEAD, skip only Create's original block. The CFH registration uses the native heat curve. */
	@Inject(method = "blazeBurner", at = @At("HEAD"), cancellable = true)
	private static void cfhcore$boilerHeat(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<Integer> cir) {
		if (AllBlocks.BLAZE_BURNER.has(state)) {
			cir.setReturnValue(BoilerHeater.NO_HEAT);
		}
	}
}
