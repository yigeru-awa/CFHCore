package com.onehumanawa.cfhcore.compat.iris.client.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.lwjgl.opengl.GL;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.logging.LogUtils;

import com.onehumanawa.cfhcore.compat.iris.client.IrisHistory;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.FinalPassRenderer", remap = false)
abstract class FinalPassRendererMixin {
	@Unique private IrisHistory cfhcore$history;

	/** At construction, filter the completed swap list only when all three full-coverage outputs are known. */
	@ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
		target = "Lcom/google/common/collect/ImmutableList$Builder;build()Lcom/google/common/collect/ImmutableList;"))
	private ImmutableList<?> cfhcore$copies(ImmutableList<?> copies, @Coerce Object pipeline,
			@Coerce Object programs, @Coerce Object targets) {
		if (!(programs instanceof IrisHistory.Programs set) || !set.cfhcore$canRotate()
				|| !(targets instanceof IrisHistory.Targets owner)) {
			return copies;
		}
		// Legacy attachment changes would also change the currently bound framebuffer.
		var gl = GL.getCapabilities();
		if (!gl.OpenGL45 && !gl.GL_ARB_direct_state_access) {
			return copies;
		}
		IrisHistory history = owner.cfhcore$history();
		ImmutableList<?> remaining = history.remainingCopies(copies);
		if (remaining != copies) {
			cfhcore$history = history;
			LogUtils.getLogger().info("CFHCore enabled Iris history rotation for Complementary Unbound r5.10.1");
		}
		return remaining;
	}

	/** At renderFinalPass TAIL, all consumers have finished and Iris has released its sampler bindings. */
	@Inject(method = "renderFinalPass", at = @At("TAIL"))
	private void cfhcore$rotate(CallbackInfo ci) {
		if (cfhcore$history != null) {
			cfhcore$history.rotate();
		}
	}
}
