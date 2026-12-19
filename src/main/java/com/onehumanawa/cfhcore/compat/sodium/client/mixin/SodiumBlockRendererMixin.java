package com.onehumanawa.cfhcore.compat.sodium.client.mixin;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import com.onehumanawa.cfhcore.foundation.ctm.CTMRenderState;

import net.caffeinemc.mods.sodium.client.world.LevelSlice;

// CFH: Sodium builds terrain without invoking the vanilla tessellator. Keep its types in the optional hook.
/**
 * Supply a CTM frame while Sodium collects vanilla-style quads for a terrain block.
 * The slice exposes world coordinates and treats neighbors outside its boundary as open.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext", remap = false)
public abstract class SodiumBlockRendererMixin {

	@Shadow
	@Nullable
	protected LevelSlice slice;

	@Shadow
	@Nullable
	protected BlockPos pos;

	/** At bufferDefaultModel HEAD, only models capable of delegating to a CTM wrapper need a frame. */
	@Inject(method = "bufferDefaultModel", at = @At("HEAD"))
	private void cfhcore$ctm$pushRenderState(BakedModel model, BlockState state, CallbackInfo ci) {
		if (model.getClass() != SimpleBakedModel.class && slice != null && pos != null) {
			CTMRenderState.push(slice, pos);
		}
	}

	/** At bufferDefaultModel RETURN, pop exactly the model kinds that passed the HEAD guard. */
	@Inject(method = "bufferDefaultModel", at = @At("RETURN"))
	private void cfhcore$ctm$popRenderState(BakedModel model, BlockState state, CallbackInfo ci) {
		if (model.getClass() != SimpleBakedModel.class && slice != null && pos != null) {
			CTMRenderState.pop();
		}
	}
}
