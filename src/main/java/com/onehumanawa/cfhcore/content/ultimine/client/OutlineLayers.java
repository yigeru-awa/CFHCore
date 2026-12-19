package com.onehumanawa.cfhcore.content.ultimine.client;

import java.util.List;
import java.util.OptionalDouble;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Both passes leave the world's depth buffer untouched. */
final class OutlineLayers extends RenderType {
	private static final RenderType SURFACE = layer("cfhcore_selection", LEQUAL_DEPTH_TEST);
	private static final RenderType FAINT = layer("cfhcore_selection_faint", NO_DEPTH_TEST);
	private static final RenderType[] LAYERS = {SURFACE, FAINT};

	private OutlineLayers() {
		super("cfhcore_outline", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINES,
			256, false, false, () -> {}, () -> {});
	}

	private static RenderType layer(String name, DepthTestStateShard depth) {
		return create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINES, 4096,
			CompositeState.builder()
				.setShaderState(POSITION_COLOR_SHADER)
				.setLineState(new LineStateShard(OptionalDouble.empty()))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setDepthTestState(depth)
				.setWriteMaskState(COLOR_WRITE)
				.createCompositeState(false));
	}

	static void draw(MultiBufferSource.BufferSource buffers, Matrix4f pose, List<SelectionOutline.Edge> edges) {
		for (var layer : LAYERS) {
			int alpha = layer == SURFACE ? 255 : 45;
			var vertices = buffers.getBuffer(layer);
			for (var edge : edges) {
				vertices.addVertex(pose, edge.x(), edge.y(), edge.z()).setColor(255, 255, 255, alpha);
				vertices.addVertex(pose, edge.endX(), edge.endY(), edge.endZ()).setColor(255, 255, 255, alpha);
			}
			buffers.endBatch(layer);
		}
	}
}
