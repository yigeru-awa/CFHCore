package com.onehumanawa.cfhcore.compat.iris.client.mixin;

import java.nio.file.Path;
import java.util.Map;

import com.google.common.collect.ImmutableList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.onehumanawa.cfhcore.compat.iris.client.IrisHistory;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.ShaderPack", remap = false)
abstract class ShaderPackMixin implements IrisHistory.Pack {
	@Unique private boolean cfhcore$unbound;

	/** At the four-argument ShaderPack constructor's return, verify the archive and default options. */
	@Inject(method = "<init>(Ljava/nio/file/Path;Ljava/util/Map;Lcom/google/common/collect/ImmutableList;Z)V",
		at = @At("RETURN"))
	private void cfhcore$verify(Path root, Map<?, ?> options, ImmutableList<?> defines, boolean zip, CallbackInfo ci) {
		cfhcore$unbound = zip && options.isEmpty() && IrisHistory.isUnbound(root);
	}

	@Override
	public boolean cfhcore$isUnbound() {
		return cfhcore$unbound;
	}
}
