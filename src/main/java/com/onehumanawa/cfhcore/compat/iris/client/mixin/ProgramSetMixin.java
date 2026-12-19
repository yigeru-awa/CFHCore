package com.onehumanawa.cfhcore.compat.iris.client.mixin;

import java.util.function.Function;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.onehumanawa.cfhcore.compat.iris.client.IrisHistory;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.programs.ProgramSet", remap = false)
abstract class ProgramSetMixin implements IrisHistory.Programs {
	@Unique private IrisHistory.Pack cfhcore$overworld;

	/** At ProgramSet construction return, retain only the world0 owner. Its constructor may still be running. */
	@Inject(method = "<init>", at = @At("RETURN"))
	private void cfhcore$identify(@Coerce Object path, Function<?, ?> source, @Coerce Object properties,
			@Coerce Object pack, CallbackInfo ci) {
		if ("AbsolutePackPath {/world0}".equals(path.toString()) && pack instanceof IrisHistory.Pack owner) {
			cfhcore$overworld = owner;
		}
	}

	@Override
	public boolean cfhcore$canRotate() {
		return cfhcore$overworld != null && cfhcore$overworld.cfhcore$isUnbound();
	}
}
