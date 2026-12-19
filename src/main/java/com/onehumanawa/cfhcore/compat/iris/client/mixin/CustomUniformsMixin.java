package com.onehumanawa.cfhcore.compat.iris.client.mixin;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CustomUniforms evaluates a shared snapshot in update(), then pushes the same values
 * at every shader bind. GL retains them per linked program. Dynamic per-draw uniforms
 * and sampler bindings live in separate Iris objects and must still run on every bind.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.custom.CustomUniforms", remap = false)
abstract class CustomUniformsMixin {
	@Unique private final Set<Object> cfhcore$uploaded = Collections.newSetFromMap(new IdentityHashMap<>());

	/** At update, assignTo, mapholderToPass and optimise HEAD, invalidate the previous values or locations. */
	@Inject(method = {"update", "assignTo", "mapholderToPass", "optimise"}, at = @At("HEAD"))
	private void cfhcore$invalidate(CallbackInfo ci) {
		cfhcore$uploaded.clear();
	}

	/** After the location lookup in push, use Iris's empty path for an already populated program. */
	@ModifyExpressionValue(method = "push", at = @At(value = "INVOKE",
		target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
	private Object cfhcore$oncePerSnapshot(Object locations, Object pass) {
		return locations != null && cfhcore$uploaded.add(pass) ? locations : null;
	}
}
