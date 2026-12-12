package com.onehumanawa.cfhcore.content.burner.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import com.onehumanawa.cfhcore.CFHAllBlocks;

import com.tterrag.registrate.util.entry.BlockEntry;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;

@Mixin(targets = "com.simibubi.create.infrastructure.ponder.scenes.ProcessingScenes", remap = false)
abstract class ProcessingBurnerMixin {
	/** At blazeBurner HEAD, swap the structure's burner before the first reveal and later heat changes. */
	@Inject(method = "blazeBurner", at = @At("HEAD"))
	private static void cfhcore$hearth(SceneBuilder scene, SceneBuildingUtil util, CallbackInfo ci) {
		scene.world().setBlock(util.grid().at(2, 1, 2), CFHAllBlocks.BURNER.getDefaultState(), false);
	}

	/** Substitute the BLAZE_BURNER field read in ProcessingScenes.mixing and compacting. */
	@ModifyExpressionValue(method = {"mixing", "compacting"},
		at = @At(value = "FIELD", target = "Lcom/simibubi/create/AllBlocks;BLAZE_BURNER:"
			+ "Lcom/tterrag/registrate/util/entry/BlockEntry;"))
	private static BlockEntry<?> cfhcore$burner(BlockEntry<?> original) {
		return CFHAllBlocks.BURNER;
	}
}
