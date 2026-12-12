package com.onehumanawa.cfhcore.content.sky.client;

import java.io.IOException;

import org.joml.Matrix4f;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.compat.iris.IrisSkyOwnership;

/** A single camera-relative star layer in the vanilla celestial pass, independent of Photon particles. */
@EventBusSubscriber(modid = CFHCore.MOD_ID, value = Dist.CLIENT)
public final class GalacticSky {
	private static final ResourceLocation MAP = CFHCore.location("textures/sky/galactic_survey.png");
	// Keep the corners inside the far plane even at the minimum render distance.
	private static final float RADIUS = 56F;
	private static ShaderInstance shader;

	private GalacticSky() {
	}

	@SubscribeEvent
	public static void register(RegisterShadersEvent event) {
		shader = null;
		try {
			ShaderInstance program = new ShaderInstance(event.getResourceProvider(), CFHCore.location("galactic_sky"), DefaultVertexFormat.POSITION);
			event.registerShader(program, loaded -> shader = loaded);
		} catch (IOException exception) {
			LogUtils.getLogger().warn("Galactic sky shader could not be loaded; keeping vanilla stars", exception);
		}
	}

	public static boolean draw(Mesh mesh, ClientLevel level, Camera camera, float partialTick, Matrix4f modelView, Matrix4f projection) {
		ShaderInstance program = shader;
		if (program == null || level == null || level.dimension() != Level.OVERWORLD || camera.getFluidInCamera() != FogType.NONE
				|| IrisSkyOwnership.isShaderPackActive()) {
			return false;
		}
		Minecraft minecraft = Minecraft.getInstance();
		// Use the native celestial brightness given to this draw, including rain and other modifiers.
		float visibility = RenderSystem.getShaderColor()[3] * 2F;
		if (visibility <= 0) {
			return true;
		}
		var textures = minecraft.getTextureManager();
		AbstractTexture survey = textures.getTexture(MAP, null);
		if (survey == null) {
			textures.getTexture(MAP);
			survey = textures.getTexture(MAP, null);
		}
		if (survey == null || survey == MissingTextureAtlasSprite.getTexture()) {
			return false;
		}
		float angle = level.getTimeOfDay(partialTick) * Mth.TWO_PI;
		float thunder = level.getThunderLevel(partialTick);
		program.safeGetUniform("SkyView").set((float) Math.cos(angle), (float) -Math.sin(angle),
			Mth.clamp(visibility * (1F - thunder * .85F), 0F, 1F), level.getMoonPhase() == 4 ? 0F : 1F);
		program.setSampler("GalacticSurvey", survey);
		// The native star blend is additive; keep the destination alpha outside the star disc intact.
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
			GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
		try {
			mesh.draw(program, modelView, projection);
		} finally {
			RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
				GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		}
		return true;
	}

	/** Per-LevelRenderer GPU mesh; the camera sees the inside of the cube. */
	public static final class Mesh implements AutoCloseable {
		private VertexBuffer buffer;

		private void draw(ShaderInstance program, Matrix4f modelView, Matrix4f projection) {
			if (buffer == null) {
				buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
				buffer.bind();
				BufferBuilder mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
				face(mesh, 1, 0, 0, 0, 0, 1, 0, 1, 0);
				face(mesh, -1, 0, 0, 0, 0, -1, 0, 1, 0);
				face(mesh, 0, 1, 0, 1, 0, 0, 0, 0, 1);
				face(mesh, 0, -1, 0, -1, 0, 0, 0, 0, 1);
				face(mesh, 0, 0, 1, -1, 0, 0, 0, 1, 0);
				face(mesh, 0, 0, -1, 1, 0, 0, 0, 1, 0);
				buffer.upload(mesh.buildOrThrow());
			} else {
				buffer.bind();
			}
			buffer.drawWithShader(modelView, projection, program);
		}

		private static void face(BufferBuilder mesh, int x, int y, int z, int ux, int uy, int uz, int vx, int vy, int vz) {
			mesh.addVertex(RADIUS * (x - ux - vx), RADIUS * (y - uy - vy), RADIUS * (z - uz - vz));
			mesh.addVertex(RADIUS * (x + ux - vx), RADIUS * (y + uy - vy), RADIUS * (z + uz - vz));
			mesh.addVertex(RADIUS * (x + ux + vx), RADIUS * (y + uy + vy), RADIUS * (z + uz + vz));
			mesh.addVertex(RADIUS * (x - ux + vx), RADIUS * (y - uy + vy), RADIUS * (z - uz + vz));
		}

		@Override
		public void close() {
			if (buffer != null) {
				buffer.close();
				buffer = null;
			}
		}
	}
}
