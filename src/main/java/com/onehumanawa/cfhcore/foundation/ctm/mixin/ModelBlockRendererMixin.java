package com.onehumanawa.cfhcore.foundation.ctm.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import com.onehumanawa.cfhcore.foundation.ctm.CTMRenderState;

/**
 * Hands the block being rendered over to {@link CTMRenderState} so CTM-wrapped baked
 * models can look up their neighbours while their quads are collected.
 */
@Mixin(ModelBlockRenderer.class)
public class ModelBlockRendererMixin {

	/** At tesselateBlock HEAD, skip only vanilla's direct list lookup. Wrappers and subclasses may delegate. */
	@Inject(method = "tesselateBlock", at = @At("HEAD"))
	private void cfhcore$ctm$pushRenderState(BlockAndTintGetter level, BakedModel model, BlockState state,
			BlockPos pos, PoseStack poseStack, VertexConsumer consumer, boolean checkSides, RandomSource random,
			long seed, int packedOverlay, CallbackInfo ci) {
		if (model.getClass() != SimpleBakedModel.class) {
			CTMRenderState.push(level, pos);
		}
	}

	/** At tesselateBlock RETURN, restore the outer context using the same model guard. */
	@Inject(method = "tesselateBlock", at = @At("RETURN"))
	private void cfhcore$ctm$popRenderState(BlockAndTintGetter level, BakedModel model, BlockState state,
			BlockPos pos, PoseStack poseStack, VertexConsumer consumer, boolean checkSides, RandomSource random,
			long seed, int packedOverlay, CallbackInfo ci) {
		if (model.getClass() != SimpleBakedModel.class) {
			CTMRenderState.pop();
		}
	}
}
