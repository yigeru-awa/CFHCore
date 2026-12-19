package com.onehumanawa.cfhcore.compat.iris.client.mixin;

import java.util.function.IntSupplier;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import com.onehumanawa.cfhcore.compat.iris.client.IrisHistory;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.samplers.IrisSamplers", remap = false)
abstract class IrisSamplersMixin {
	/**
	 * In addWorldDepthSamplers and addCompositeSamplers, inspect the result of addDynamicSampler.
	 * Iris resolves the texture object before checking the linked uniform. Discount that getter
	 * only when the real registration failed. Keep every active sampler and its original unit.
	 */
	@WrapOperation(method = {"addWorldDepthSamplers", "addCompositeSamplers"}, at = @At(value = "INVOKE",
		target = "Lnet/irisshaders/iris/gl/sampler/SamplerHolder;addDynamicSampler"
			+ "(Ljava/util/function/IntSupplier;[Ljava/lang/String;)Z"), require = 6)
	private static boolean cfhcore$register(@Coerce Object holder, IntSupplier texture, String[] names,
			Operation<Boolean> original, @Coerce Object samplers, @Coerce Object targets) {
		boolean used = original.call(holder, texture, names);
		if (!used && names.length == 1 && targets instanceof IrisHistory.Targets owner) {
			owner.cfhcore$unusedDepth(names[0]);
		}
		return used;
	}
}
