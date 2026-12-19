package com.onehumanawa.cfhcore.compat.emi.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import com.onehumanawa.cfhcore.content.slate.core.screen.ContainerMotion;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

@Pseudo
@Mixin(targets = "dev.emi.emi.screen.StackBatcher", remap = false)
abstract class EmiStackBatcherMixin {
	/**
	 * At StackBatcher.isEnabled RETURN, use EMI's immediate path while the container moves.
	 * Both render and draw check this flag, so no frame can bake or replay a transient pose.
	 */
	@ModifyReturnValue(method = "isEnabled()Z", at = @At("RETURN"), require = 0)
	private static boolean cfhcore$batchStableFrames(boolean enabled) {
		return enabled && !ContainerMotion.active();
	}
}
