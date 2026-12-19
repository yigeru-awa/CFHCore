package com.onehumanawa.cfhcore.content.precision.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;
import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.precision.optics.OpticalHeadEntity;

import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;

/** Extends the fixed lens collars into the clear block between the machine and the workpiece. */
public final class OpticalHeadRenderer extends ShaftRenderer<OpticalHeadEntity> {
	private static final PartialModel FOCUS = PartialModel.of(CFHCore.location("block/exposure_focus"));
	private static final PartialModel PROBE = PartialModel.of(CFHCore.location("block/analysis_probe"));
	private static final int CYAN = 0x75ECFF;
	private static final int AMBER = 0xFFBC5E;
	private static final float PIXEL = 1 / 16f;
	private static final float BEAM_END_Y = -12;

	// A depot can draw its items after the head. Test against opaque surfaces without occluding later draws.
	private static final RenderType BEAM = RenderType.create("cfhcore_optical_beam",
		DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536,
		RenderType.CompositeState.builder()
			.setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
			.setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
			.setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
			.setWriteMaskState(RenderStateShard.COLOR_WRITE)
			.createCompositeState(false));

	private OpticalHeadRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	/** Load the partials during client registration, before the first model bake. */
	public static void register(IEventBus bus) {
		bus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
			event.registerBlockEntityRenderer(CFHAllContentRegistries.OPTICAL_HEAD.get(), OpticalHeadRenderer::new));
	}

	@Override
	protected void renderSafe(OpticalHeadEntity head, float partialTicks, PoseStack pose,
			MultiBufferSource buffers, int light, int overlay) {
		super.renderSafe(head, partialTicks, pose, buffers, light, overlay);
		float progress = head.workProgress(partialTicks);
		if (progress <= 0 || progress >= 1) {
			return;
		}

		// Ease into focus during the first quarter and retract during the last quarter.
		float stroke = Math.min(1, 4 * Math.min(progress, 1 - progress));
		float travel = stroke * stroke * (3 - 2 * stroke);
		float scan = Mth.clamp(2 * progress - .5f, 0, 1);
		pose.pushPose();
		pose.translate(.5f, 0, .5f);
		if (getRotationAxisOf(head) == Direction.Axis.X) {
			pose.mulPose(Axis.YP.rotationDegrees(90));
		}
		var solid = buffers.getBuffer(RenderType.solid());
		if (head.isAnalyzer()) {
			float sweep = Mth.cos(scan * Mth.PI);
			float left = travel * (5 + sweep);
			float right = travel * (5 - sweep);
			lens(head, PROBE, -3.5f, left, pose, solid, light, overlay);
			lens(head, PROBE, 3.5f, right, pose, solid, light, overlay);
			var beam = buffers.getBuffer(BEAM);
			illuminate(pose, beam, -3.5f, left, -3 * sweep, .55f, travel, CYAN);
			illuminate(pose, beam, 3.5f, right, 3 * sweep, .55f, travel, AMBER);
		} else {
			float depth = 7 * travel;
			lens(head, FOCUS, 0, depth, pose, solid, light, overlay);
			float pulse = .8f + .2f * Mth.cos(scan * Mth.TWO_PI * 2);
			illuminate(pose, buffers.getBuffer(BEAM), 0, depth, 0, 1.5f, travel * pulse, CYAN);
		}
		pose.popPose();
	}

	private static void lens(OpticalHeadEntity head, PartialModel part, float x, float depth, PoseStack pose,
			VertexConsumer solid, int light, int overlay) {
		pose.pushPose();
		pose.translate(x * PIXEL - .5f, -depth * PIXEL, -.5f);
		CachedBuffers.partial(part, head.getBlockState()).light(light).overlay(overlay).renderInto(pose, solid);
		pose.popPose();
	}

	/** Fade to zero alpha above the stack, leaving the workpiece clear even at the end of a scan. */
	private static void illuminate(PoseStack pose, VertexConsumer beam, float x, float depth,
			float sweep, float radius, float brightness, int rgb) {
		float intensity = Math.max(0, brightness * 2 - 1);
		if (intensity == 0) {
			return;
		}
		int source = (int) (90 * intensity) << 24 | rgb;
		float aperture = radius > 1 ? 2 : 1;
		float center = x * .35f;
		Matrix4f matrix = pose.last().pose();
		for (int i = 0; i < 4; i++) {
			int dx = i == 0 || i == 3 ? -1 : 1;
			int dz = i < 2 ? -1 : 1;
			vertex(beam, matrix, x + dx * aperture, -depth, dz * aperture, source);
			vertex(beam, matrix, x - dz * aperture, -depth, dx * aperture, source);
			vertex(beam, matrix, center - dz * radius, BEAM_END_Y, sweep + dx * radius, rgb);
			vertex(beam, matrix, center + dx * radius, BEAM_END_Y, sweep + dz * radius, rgb);
		}
	}

	private static void vertex(VertexConsumer beam, Matrix4f matrix, float x, float y, float z, int color) {
		beam.addVertex(matrix, x * PIXEL, y * PIXEL, z * PIXEL).setColor(color);
	}
}
