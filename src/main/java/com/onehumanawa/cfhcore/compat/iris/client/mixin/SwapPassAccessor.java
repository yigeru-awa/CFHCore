package com.onehumanawa.cfhcore.compat.iris.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.onehumanawa.cfhcore.compat.iris.client.IrisHistory;

/** Read the logical buffer index from Iris's private swap descriptor. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.FinalPassRenderer$SwapPass", remap = false)
public interface SwapPassAccessor extends IrisHistory.Copy {
	@Override
	@Accessor("target")
	int cfhcore$target();
}
