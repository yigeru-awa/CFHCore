package com.onehumanawa.cfhcore.content.interfaceui.client;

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
import net.minecraft.util.Mth;

/** Batches colored quads in Minecraft's GUI pass; no sprites, texture binds or extra render targets. */
public final class OrbitalGeometry {
	private static final float[] SMALL_ARC = {0F, .5F, .8660254F, 1F};
	private static final float[] LARGE_ARC = {0F, .1950903F, .3826834F, .5555702F, .7071068F, .8314696F, .9238795F, .9807853F, 1F};

	private final GuiGraphics graphics;
	private final Matrix4f pose;
	private final VertexConsumer vertices;
	private final BufferBuilder immediate;
	private final int z;
	private boolean smoothEdges;

	public OrbitalGeometry(GuiGraphics graphics, int z) {
		this(graphics, z, false);
	}

	/** Use the GUI blend state for transparent controls, without altering the caller's shader color. */
	public static OrbitalGeometry widget(GuiGraphics graphics, int z) {
		return new OrbitalGeometry(graphics, z, true);
	}

	private OrbitalGeometry(GuiGraphics graphics, int z, boolean buffered) {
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

	public void gradient(float x, float y, float w, float h, int top, int bottom) {
		if (w > 0 && h > 0) {
			vertex(x, y, top);
			vertex(x, y + h, bottom);
			vertex(x + w, y + h, bottom);
			vertex(x + w, y, top);
		}
	}

	public void rect(float x, float y, float w, float h, int color) {
		gradient(x, y, w, h, color, color);
	}

	/** A strip with independently positioned ends lets a curved horizon and its glow share the same edge. */
	public void ribbon(float left, float right, float upperLeft, float upperRight, float lowerLeft, float lowerRight,
			int top, int bottom) {
		vertex(left, upperLeft, top);
		vertex(left, lowerLeft, bottom);
		vertex(right, lowerRight, bottom);
		vertex(right, upperRight, top);
	}

	public void frame(float x, float y, float w, float h, int color) {
		rect(x, y, w, 0.8F, color);
		rect(x, y + h - 0.8F, w, 0.8F, color);
		rect(x, y + 0.8F, 0.8F, h - 1.6F, color);
		rect(x + w - 0.8F, y + 0.8F, 0.8F, h - 1.6F, color);
	}

	public void plate(float x, float y, float w, float h, float radius, int top, int bottom) {
		rounded(x, y, w, h, radius, 0, 0, top, bottom);
	}

	/** Emit one rounded fill with an optional inside rim and a one-physical-pixel coverage fringe. */
	public void rounded(float x, float y, float w, float h, float radius, float stroke, int edge, int top, int bottom) {
		if (w <= 0 || h <= 0 || ((edge | top | bottom) >>> 24) == 0) {
			return;
		}
		smoothEdges = true;
		float half = Math.min(w, h) * .5F;
		float r = Mth.clamp(radius, 0, half);
		float feather = Math.min(half * .6F, .8F / (float) Minecraft.getInstance().getWindow().getGuiScale());
		float border = Math.min(half, Math.max(0, stroke));
		boolean outlined = border > 0;
		boolean filled = border < half && ((top | bottom) >>> 24) != 0;
		float[] arc = r > 5 ? LARGE_ARC : SMALL_ARC;
		int step = arc.length;
		int count = step * 4;
		int middle = shade(top, bottom, .5F);
		for (int i = 0; i < count; i++) {
			int next = (i + 1) % count;
			float ax = point(i, x, w, r, 0, arc, true);
			float ay = point(i, y, h, r, 0, arc, false);
			float bx = point(next, x, w, r, 0, arc, true);
			float by = point(next, y, h, r, 0, arc, false);
			float fx = point(i, x, w, r, -feather, arc, true);
			float fy = point(i, y, h, r, -feather, arc, false);
			float gx = point(next, x, w, r, -feather, arc, true);
			float gy = point(next, y, h, r, -feather, arc, false);
			int ca = shade(top, bottom, (ay - y) / h);
			int cb = shade(top, bottom, (by - y) / h);
			int ea = outlined ? edge : ca;
			int eb = outlined ? edge : cb;
			vertex(fx, fy, ea & 0xFFFFFF);
			vertex(gx, gy, eb & 0xFFFFFF);
			vertex(bx, by, eb);
			vertex(ax, ay, ea);
			if (outlined) {
				float ix = point(i, x, w, r, border, arc, true);
				float iy = point(i, y, h, r, border, arc, false);
				float jx = point(next, x, w, r, border, arc, true);
				float jy = point(next, y, h, r, border, arc, false);
				vertex(ax, ay, edge);
				vertex(bx, by, edge);
				vertex(jx, jy, edge);
				vertex(ix, iy, edge);
				ax = ix;
				ay = iy;
				bx = jx;
				by = jy;
				ca = shade(top, bottom, (ay - y) / h);
				cb = shade(top, bottom, (by - y) / h);
			}
			if (filled) {
				vertex(x + w * .5F, y + h * .5F, middle);
				vertex(ax, ay, ca);
				vertex(bx, by, cb);
				vertex(bx, by, cb);
			}
		}
	}

	private static float point(int i, float start, float extent, float r, float inset, float[] arc, boolean horizontal) {
		int corner = i / arc.length;
		int sample = i % arc.length;
		boolean far = horizontal ? corner >= 2 : corner == 1 || corner == 2;
		boolean reverse = horizontal ? (corner & 1) != 0 : (corner & 1) == 0;
		float t = arc[reverse ? arc.length - 1 - sample : sample];
		float cornerRadius = Math.max(r, inset);
		float offset = cornerRadius - t * (cornerRadius - inset);
		return far ? start + extent - offset : start + offset;
	}

	private static int shade(int top, int bottom, float t) {
		if (top == bottom) {
			return top;
		}
		int color = 0;
		for (int shift = 0; shift <= 24; shift += 8) {
			color |= Math.round(Mth.lerp(t, (top >>> shift) & 255, (bottom >>> shift) & 255)) << shift;
		}
		return color;
	}

	/** An asymmetric instrument panel, with inside stroke and fractional coverage along its six edges. */
	public void instrument(float x, float y, float w, float h, float cut, float stroke, int edge, int top, int bottom) {
		if (w <= 0 || h <= 0 || ((edge | top | bottom) >>> 24) == 0) {
			return;
		}
		float half = Math.min(w, h) * .5F;
		float corner = Math.min(half, Math.max(.1F, cut));
		float feather = Math.min(corner * .75F, .75F / (float) Minecraft.getInstance().getWindow().getGuiScale());
		float inset = Mth.clamp(stroke, 0, half);
		boolean outlined = inset > 0;
		boolean filled = inset < half && ((top | bottom) >>> 24) != 0;
		int middle = shade(top, bottom, .5F);
		// A parallel line offset along the diagonal changes its corner coordinate by (sqrt(2) - 1) * inset.
		float outerCut = corner - .41421356F * feather;
		float innerCut = Mth.clamp(corner + .41421356F * inset, inset, half);
		smoothEdges = true;
		for (int i = 0; i < 6; i++) {
			int j = (i + 1) % 6;
			float ax = x + instrumentX(i, w, corner, 0);
			float ay = y + instrumentY(i, h, corner, 0);
			float bx = x + instrumentX(j, w, corner, 0);
			float by = y + instrumentY(j, h, corner, 0);
			int ca = shade(top, bottom, (ay - y) / h);
			int cb = shade(top, bottom, (by - y) / h);
			int ea = outlined ? edge : ca;
			int eb = outlined ? edge : cb;
			vertex(x + instrumentX(i, w, outerCut, -feather), y + instrumentY(i, h, outerCut, -feather), ea & 0xFFFFFF);
			vertex(x + instrumentX(j, w, outerCut, -feather), y + instrumentY(j, h, outerCut, -feather), eb & 0xFFFFFF);
			vertex(bx, by, eb);
			vertex(ax, ay, ea);
			if (outlined) {
				float ix = x + instrumentX(i, w, innerCut, inset);
				float iy = y + instrumentY(i, h, innerCut, inset);
				float jx = x + instrumentX(j, w, innerCut, inset);
				float jy = y + instrumentY(j, h, innerCut, inset);
				vertex(ax, ay, edge);
				vertex(bx, by, edge);
				vertex(jx, jy, edge);
				vertex(ix, iy, edge);
				ax = ix;
				ay = iy;
				bx = jx;
				by = jy;
				ca = shade(top, bottom, (ay - y) / h);
				cb = shade(top, bottom, (by - y) / h);
			}
			if (filled) {
				vertex(x + w * .5F, y + h * .5F, middle);
				vertex(ax, ay, ca);
				vertex(bx, by, cb);
				vertex(bx, by, cb);
			}
		}
	}

	private static float instrumentX(int corner, float width, float diagonal, float inset) {
		return switch (corner) {
			case 0 -> diagonal;
			case 1, 2 -> inset;
			case 3 -> width - diagonal;
			default -> width - inset;
		};
	}

	private static float instrumentY(int corner, float height, float diagonal, float inset) {
		return switch (corner) {
			case 0, 5 -> inset;
			case 1 -> diagonal;
			case 2, 3 -> height - inset;
			default -> height - diagonal;
		};
	}

	public void line(float x1, float y1, float x2, float y2, float weight, int color) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		float length = (float) Math.sqrt(dx * dx + dy * dy);
		if (length <= 0) {
			return;
		}
		float nx = -dy * weight / (2 * length);
		float ny = dx * weight / (2 * length);
		vertex(x1 - nx, y1 - ny, color);
		vertex(x1 + nx, y1 + ny, color);
		vertex(x2 + nx, y2 + ny, color);
		vertex(x2 - nx, y2 - ny, color);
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

	private void vertex(float x, float y, int color) {
		vertices.addVertex(pose, x, y, z).setColor(color);
	}
}
