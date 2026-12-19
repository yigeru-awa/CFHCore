package com.onehumanawa.cfhcore.content.slate.quests.client.view;

import java.util.EnumMap;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.onehumanawa.cfhcore.content.slate.quests.model.Quest.Shape;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;

/** Normalized clockwise contours shared by the editor, map and progress overlays. */
final class NodeMesh {
	private static final int STEPS = 120;
	private static final EnumMap<Shape, Point[]> PATHS = new EnumMap<>(Shape.class);

	private record Point(float x, float y) {}

	private NodeMesh() {}

	private static Point[] contour(Shape shape) {
		Point[] path = new Point[STEPS + 1];
		for (int i = 0; i < STEPS; i++) {
			double a = Math.TAU * i / STEPS;
			double x = Math.sin(a);
			double y = -Math.cos(a);
			double radius = switch (shape) {
				case CIRCLE -> 1;
				case DIAMOND -> 1 / (Math.abs(x) + Math.abs(y));
				case HEXAGON -> polygon(a, 6);
				case PENTAGON -> polygon(a + Math.PI / 5, 5);
				case SQUARE -> 1 / Math.max(Math.abs(x), Math.abs(y));
				case OCTAGON -> Math.min(1 / Math.max(Math.abs(x), Math.abs(y)), Math.sqrt(2) / (Math.abs(x) + Math.abs(y)));
				case ROUNDED -> Math.pow(Math.pow(x, 6) + Math.pow(y, 6), -1.0 / 6);
				case GEAR -> .87 + .13 * Math.clamp(Math.cos(10 * a) * 2, 0, 1);
				case STAR -> .52 / Math.cos(Math.PI / 3 - Math.abs(Math.IEEEremainder(a, Math.TAU / 5)));
				case SHIELD -> 1 / Math.max(Math.max(Math.abs(x), -y), y + .45 * Math.abs(x));
				default -> 1;
			};
			if (shape == Shape.HEART) {
				x = x * x * x;
				y = (-13 * Math.cos(a) + 5 * Math.cos(2 * a) + 2 * Math.cos(3 * a) + Math.cos(4 * a)) / 17;
				radius = 1;
			}
			path[i] = new Point((float) (x * radius), (float) (y * radius));
		}
		path[STEPS] = path[0];
		return path;
	}

	private static double polygon(double angle, int sides) {
		return Math.cos(Math.PI / sides) / Math.cos(Math.IEEEremainder(angle, Math.TAU / sides));
	}

	static void fill(GuiGraphics g, Shape shape, int r, int rows, int color) {
		draw(g, shape, r + .5F, 0, 1, 0, 0, 0, rows - r - .5F, color);
	}

	static void stroke(GuiGraphics g, Shape shape, float r, float fraction, int period, int on, float phase, int color) {
		if (r > 0) {
			draw(g, shape, r + .5F, Math.max(.01F, r - .5F), fraction, period, on, phase, Float.MAX_VALUE, color);
		}
	}

	private static void draw(GuiGraphics g, Shape shape, float outer, float inner, float fraction,
			int period, int on, float phase, float clip, int color) {
		if (shape == Shape.NONE || fraction <= 0 || color >>> 24 == 0) {
			return;
		}
		Point[] path = PATHS.computeIfAbsent(shape, NodeMesh::contour);
		Matrix4f pose = g.pose().last().pose();
		VertexConsumer buffer = g.bufferSource().getBuffer(RenderType.gui());
		float scale = (float) (Minecraft.getInstance().getWindow().getGuiScale() * Math.hypot(pose.m00(), pose.m01()));
		float aa = Math.min(.45F, .6F / Math.max(1, scale));
		int clear = color & 0xffffff;
		float distance = -phase;
		int end = Math.min(STEPS, Math.round(fraction * STEPS));
		for (int i = 0; i < end; i++) {
			Point a = path[i];
			Point b = path[i + 1];
			if (period > 0) {
				distance += (float) Math.hypot(b.x - a.x, b.y - a.y) * outer;
				if (distance - Math.floor(distance / period) * period >= on) {
					continue;
				}
			}
			float start = inner == 0 ? 0 : inner + aa;
			band(buffer, pose, a, b, start, outer - aa, clip, color, color);
			band(buffer, pose, a, b, outer - aa, outer + aa, clip, color, clear);
			if (inner > 0) {
				band(buffer, pose, a, b, inner - aa, start, clip, clear, color);
			}
		}
	}

	private static void band(VertexConsumer out, Matrix4f pose, Point a, Point b, float lo, float hi,
			float clip, int inside, int outside) {
		out.addVertex(pose, .5F + a.x * lo, .5F + Math.min(clip, a.y * lo), 0).setColor(inside);
		out.addVertex(pose, .5F + b.x * lo, .5F + Math.min(clip, b.y * lo), 0).setColor(inside);
		out.addVertex(pose, .5F + b.x * hi, .5F + Math.min(clip, b.y * hi), 0).setColor(outside);
		out.addVertex(pose, .5F + a.x * hi, .5F + Math.min(clip, a.y * hi), 0).setColor(outside);
	}
}
