package com.onehumanawa.cfhcore.content.gui.client;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;

/** Batches colored quads in Minecraft's GUI pass without extra textures or render targets. */
public final class OrbitalGeometry extends OrbitalMesh {
	private final GuiGraphics graphics;
	private final Matrix4f pose;
	private final VertexConsumer vertices;
	private final BufferBuilder immediate;
	private final int z;

	public OrbitalGeometry(GuiGraphics graphics, int z) {
		this(graphics, z, false);
	}

	/** Use the GUI blend state for transparent controls, without altering the caller's shader color. */
	public static OrbitalGeometry widget(GuiGraphics graphics, int z) {
		return new OrbitalGeometry(graphics, z, true);
	}

	private OrbitalGeometry(GuiGraphics graphics, int z, boolean buffered) {
		super(1F / (float) Minecraft.getInstance().getWindow().getGuiScale());
		this.graphics = graphics;
		this.z = z;
		pose = graphics.pose().last().pose();
		if (buffered) {
			immediate = null;
			vertices = graphics.bufferSource().getBuffer(RenderType.gui());
		} else {
			// Keep buffered fills and text ahead of a native-position replacement blit.
			graphics.bufferSource().endBatch();
			immediate = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
			vertices = immediate;
		}
	}

	public void finish() {
		if (immediate == null) {
			graphics.bufferSource().endBatch(RenderType.gui());
			return;
		}
		MeshData mesh = immediate.build();
		if (mesh != null) {
			RenderSystem.setShader(GameRenderer::getPositionColorShader);
			// Always enable blend for immediate-mode GUI quads so semi-transparent glass
			// colors (DSP panel backgrounds, alpha text/highlights) blend correctly.
			boolean blendWasEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
			if (!blendWasEnabled) {
				RenderSystem.enableBlend();
			}
			try {
				BufferUploader.drawWithShader(mesh);
			} finally {
				if (!blendWasEnabled) {
					RenderSystem.disableBlend();
				}
			}
		}
	}

	@Override
	void vertex(float x, float y, int color) {
		vertices.addVertex(pose, x, y, z).setColor(color);
	}
}
