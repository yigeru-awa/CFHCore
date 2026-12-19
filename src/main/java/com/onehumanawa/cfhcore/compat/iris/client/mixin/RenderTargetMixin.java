package com.onehumanawa.cfhcore.compat.iris.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

import com.onehumanawa.cfhcore.compat.iris.client.IrisHistory;

/** Exchange the existing Iris texture names. Both stay owned, resized and deleted by RenderTarget. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.targets.RenderTarget", remap = false)
abstract class RenderTargetMixin implements IrisHistory.Pair {
	@Shadow @Final @Mutable private int mainTexture;
	@Shadow @Final @Mutable private int altTexture;

	@Override
	public int cfhcore$rotate() {
		int next = mainTexture;
		mainTexture = altTexture;
		altTexture = next;
		return next;
	}
}
