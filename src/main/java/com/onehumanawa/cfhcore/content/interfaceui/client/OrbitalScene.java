package com.onehumanawa.cfhcore.content.interfaceui.client;

import java.io.IOException;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import com.onehumanawa.cfhcore.CFHCore;

/** Draws the title scene in one sampler-free pass; falls back to a matte backdrop on shader failure. */
@EventBusSubscriber(modid = CFHCore.MOD_ID, value = Dist.CLIENT)
public final class OrbitalScene {
	private static final double CYCLE_SECONDS = 240.0;
	private static final long MAX_FRAME_MILLIS = 100L;
	private static final long IDLE_MILLIS = 750L;
	private static ShaderInstance scene;
	private static long lastFrameMillis;
	private static double elapsedSeconds;

	private OrbitalScene() {
	}

	@SubscribeEvent
	public static void register(RegisterShadersEvent event) {
		scene = null;
		try {
			ShaderInstance program = new ShaderInstance(event.getResourceProvider(), CFHCore.location("orbital_scene"),
				DefaultVertexFormat.POSITION_TEX);
			event.registerShader(program, loaded -> scene = loaded);
		} catch (IOException exception) {
			LogUtils.getLogger().warn("Orbital title shader could not be loaded; using the static instrument backdrop", exception);
		}
	}

	public static void render(GuiGraphics graphics, int width, int height, float fade, boolean compact) {
		ShaderInstance program = scene;
		if (program == null) {
			graphics.fillGradient(0, 0, width, height, 0xFF13232C, 0xFF04090E);
			return;
		}
		quad(graphics, width, height, program, sceneTime(), Mth.clamp(fade, 0F, 1F), compact ? 1F : 0F);
	}

	/** Apply the escape veil to the already blurred world; never clear or copy the framebuffer. */
	public static boolean escapeVeil(GuiGraphics graphics, int width, int height) {
		ShaderInstance program = scene;
		if (program == null || height <= 0) {
			return false;
		}
		DSPCanvasScaler canvas = DSPCanvasScaler.of(width, height, Minecraft.getInstance().getWindow().getHeight());
		graphics.flush();
		boolean wasBlended = GL11.glIsEnabled(GL11.GL_BLEND);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		try {
			quad(graphics, width, height, program, height / canvas.unit(), 1F, 2F);
		} finally {
			if (!wasBlended) {
				RenderSystem.disableBlend();
			}
		}
		return true;
	}

	/** One lightweight pass, independent of the world and of any texture loading in progress. */
	public static boolean transition(GuiGraphics graphics, int width, int height, float opacity) {
		ShaderInstance program = scene;
		if (program == null || width <= 0 || height <= 0) {
			return false;
		}
		if (opacity <= 0) {
			return true;
		}
		graphics.flush();
		ShaderInstance previous = RenderSystem.getShader();
		boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
		boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
		RenderSystem.disableDepthTest();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		try {
			// Reuse the accessibility-aware clock. A zero panorama speed also freezes the loading scene.
			quad(graphics, width, height, program, sceneTime(), Mth.clamp(opacity, 0F, 1F), 3F);
		} finally {
			RenderSystem.setShader(() -> previous);
			if (depth) {
				RenderSystem.enableDepthTest();
			}
			if (!blend) {
				RenderSystem.disableBlend();
			}
		}
		return true;
	}

	private static void quad(GuiGraphics graphics, int width, int height, ShaderInstance program, float timeOrPitch, float fade, float mode) {
		if (mode < 2F) {
			graphics.flush();
		}
		program.safeGetUniform("OrbitView").set((float) width / height, timeOrPitch, fade, mode);
		RenderSystem.setShader(() -> program);
		Matrix4f pose = graphics.pose().last().pose();
		BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
		quad.addVertex(pose, 0, 0, 0).setUv(0, 0);
		quad.addVertex(pose, 0, height, 0).setUv(0, 1);
		quad.addVertex(pose, width, height, 0).setUv(1, 1);
		quad.addVertex(pose, width, 0, 0).setUv(1, 0);
		BufferUploader.drawWithShader(quad.buildOrThrow());
	}

	private static float sceneTime() {
		long now = Util.getMillis();
		long frameMillis = now - lastFrameMillis;
		lastFrameMillis = now;
		// Do not fast-forward after leaving the title screen; zero panorama speed freezes the current frame.
		if (frameMillis > 0 && frameMillis < IDLE_MILLIS) {
			double speed = Minecraft.getInstance().options.panoramaSpeed().get();
			elapsedSeconds = (elapsedSeconds + Math.min(frameMillis, MAX_FRAME_MILLIS) * 0.001 * speed) % CYCLE_SECONDS;
		}
		return (float) elapsedSeconds;
	}
}
