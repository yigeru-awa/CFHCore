package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import java.util.ArrayList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

import com.onehumanawa.cfhcore.foundation.optimization.algorithm.UsedPackagerLinks;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.logistics.packagerLink.LogisticsManager", remap = false)
abstract class LogisticsRequestMixin {
	/** Redirect NEW ArrayList between the two random draws in findPackagersForRequest. */
	@Redirect(method = "findPackagersForRequest(Ljava/util/UUID;"
		+ "Lcom/simibubi/create/content/logistics/stockTicker/PackageOrderWithCrafts;"
		+ "Lcom/simibubi/create/content/logistics/packager/IdentifiedInventory;Ljava/lang/String;)"
		+ "Lcom/google/common/collect/Multimap;",
			slice = @Slice(from = @At(value = "INVOKE", target = "Ljava/util/Random;nextInt(I)I"),
					to = @At(value = "INVOKE", target = "Ljava/util/Random;nextInt()I")),
			at = @At(value = "NEW", target = "()Ljava/util/ArrayList;"), require = 1, allow = 1)
	private static ArrayList<?> cfhcore$indexUsedLinks() {
		return new UsedPackagerLinks();
	}
}
