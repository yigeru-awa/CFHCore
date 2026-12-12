package com.onehumanawa.cfhcore.content.burner.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.level.block.state.BlockState;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;

@Mixin(value = BasinBlockEntity.class, remap = false)
abstract class BasinHeatMixin {
	/** At getHeatLevelOf HEAD, exclude the displaced burner before Create reads the shared heat property. */
	@Inject(method = "getHeatLevelOf", at = @At("HEAD"), cancellable = true)
	private static void cfhcore$basinHeat(BlockState state, CallbackInfoReturnable<HeatLevel> cir) {
		if (AllBlocks.BLAZE_BURNER.has(state)) {
			cir.setReturnValue(HeatLevel.NONE);
		}
	}
}
