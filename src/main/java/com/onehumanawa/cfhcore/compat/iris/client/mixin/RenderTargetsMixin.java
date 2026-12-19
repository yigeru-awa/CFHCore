package com.onehumanawa.cfhcore.compat.iris.client.mixin;

import com.google.common.collect.ImmutableSet;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.onehumanawa.cfhcore.compat.iris.client.IrisHistory;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.targets.RenderTargets", remap = false)
abstract class RenderTargetsMixin implements IrisHistory.Targets {
	@Unique private final IrisHistory cfhcore$history = new IrisHistory();
	@Unique private long cfhcore$handReaders;
	@Unique private long cfhcore$translucentReaders;
	@Unique private boolean cfhcore$checkedHand;
	@Unique private boolean cfhcore$checkedTranslucent;

	@Override
	public IrisHistory cfhcore$history() {
		return cfhcore$history;
	}

	/** In createColorFramebuffer, capture the owner of each alternate texture when its name is read. */
	@WrapOperation(method = "createColorFramebuffer", at = @At(value = "INVOKE",
		target = "Lnet/irisshaders/iris/targets/RenderTarget;getAltTexture()I"))
	private int cfhcore$alternate(@Coerce Object target, Operation<Integer> original,
			@Share("alternate") LocalRef<Object> alternate) {
		alternate.set(target);
		return original.call(target);
	}

	/** In createColorFramebuffer, record the actual slot after addColorAttachment, including resize rebuilds. */
	@WrapOperation(method = "createColorFramebuffer", at = @At(value = "INVOKE",
		target = "Lnet/irisshaders/iris/gl/framebuffer/GlFramebuffer;addColorAttachment(II)V"))
	private void cfhcore$attachment(@Coerce Object framebuffer, int slot, int texture, Operation<Void> original,
			ImmutableSet<?> main, int[] layout, @Share("alternate") LocalRef<Object> alternate) {
		original.call(framebuffer, slot, texture);
		if (!main.contains(layout[slot])) {
			cfhcore$history.record(layout, slot, alternate.get(), framebuffer);
			alternate.set(null);
		}
	}

	/** Count every getDepthTextureNoHand call at HEAD. Direct users outside Iris registration need a copy too. */
	@Inject(method = "getDepthTextureNoHand", at = @At("HEAD"))
	private void cfhcore$handRead(CallbackInfoReturnable<?> cir) {
		cfhcore$handReaders++;
	}

	/** Count every getDepthTextureNoTranslucents call at HEAD, including late program creation. */
	@Inject(method = "getDepthTextureNoTranslucents", at = @At("HEAD"))
	private void cfhcore$translucentRead(CallbackInfoReturnable<?> cir) {
		cfhcore$translucentReaders++;
	}

	@Override
	public void cfhcore$unusedDepth(String name) {
		if ("depthtex2".equals(name)) {
			cfhcore$handReaders--;
			cfhcore$checkedHand = true;
		} else if ("depthtex1".equals(name)) {
			cfhcore$translucentReaders--;
			cfhcore$checkedTranslucent = true;
		}
	}

	/** Cancel copyPreHandDepth at HEAD only when every request was an inactive sampler. */
	@Inject(method = "copyPreHandDepth", at = @At("HEAD"), cancellable = true)
	private void cfhcore$skipHandCopy(CallbackInfo ci) {
		if (cfhcore$checkedHand && cfhcore$handReaders == 0) {
			ci.cancel();
		}
	}

	/** Cancel copyPreTranslucentDepth at HEAD under the same condition, independently of hand depth. */
	@Inject(method = "copyPreTranslucentDepth", at = @At("HEAD"), cancellable = true)
	private void cfhcore$skipTranslucentCopy(CallbackInfo ci) {
		if (cfhcore$checkedTranslucent && cfhcore$translucentReaders == 0) {
			ci.cancel();
		}
	}
}
