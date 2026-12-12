package com.onehumanawa.cfhcore.content.sky.client.mixin;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexBuffer;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;

import com.onehumanawa.cfhcore.content.sky.client.GalacticSky;

@Mixin(LevelRenderer.class)
abstract class LevelSkyMixin {
	@Shadow private ClientLevel level;
	@Shadow private VertexBuffer starBuffer;
	@Unique private final GalacticSky.Mesh cfhcore$starMesh = new GalacticSky.Mesh();

	/** Wrap only the star buffer draw inside renderSky, after native dimension, fog and weather checks. */
	@WrapOperation(method = "renderSky", at = @At(value = "INVOKE", ordinal = 0, target =
		"Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V"),
		slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/FogRenderer;setupNoFog()V")))
	private void cfhcore$drawStars(VertexBuffer buffer, Matrix4f view, Matrix4f projection, ShaderInstance originalShader,
			Operation<Void> original, @Local(argsOnly = true) float partialTick, @Local(argsOnly = true) Camera camera) {
		if (buffer != starBuffer || !GalacticSky.draw(cfhcore$starMesh, level, camera, partialTick, view, projection)) {
			original.call(buffer, view, projection, originalShader);
		}
	}

	/** Release the lazily allocated sky mesh when LevelRenderer#close begins. */
	@Inject(method = "close", at = @At("HEAD"))
	private void cfhcore$closeSky(CallbackInfo ci) {
		cfhcore$starMesh.close();
	}
}
