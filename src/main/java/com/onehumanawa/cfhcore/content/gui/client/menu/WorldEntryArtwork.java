package com.onehumanawa.cfhcore.content.gui.client.menu;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry;

/** Procedural accents for vanilla and NeoForge world rows; this class never opens or changes a save. */
public final class WorldEntryArtwork {
	private static final int ICON_SIZE = 32;
	private static final int ICON_GUTTER = 3;
	private static final int MINT = 0xFF72F5DC;
	private static final int PALE_MINT = 0xFFAEDED4;
	private static final int INK = 0xFF121D21;
	private static final int AMBER = 0xFFFFD681;
	private static final int PALE_AMBER = 0xFFFFE5B1;
	private static final int CORAL = 0xFFFFA99E;
	private static final int PALE_CORAL = 0xFFFFC4B8;
	private static final int NAME = 0xFFEDF8F3;
	private static final int METADATA = 0xFFB0C3BD;

	private WorldEntryArtwork() {
	}

	public static int textColor(int original) {
		return switch (original) {
			case 0x00FFFFFF -> NAME;
			case 0xFF808080 -> METADATA;
			default -> original;
		};
	}

	/** The missing-icon image is stock chrome, unlike a world's uploaded FaviconTexture. */
	public static boolean placeholder(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height) {
		if (!isSquare(width, height) || !id.getNamespace().equals("minecraft")
				|| !id.getPath().equals("textures/misc/unknown_server.png")) {
			return false;
		}
		OrbitalGeometry mesh = OrbitalGeometry.widget(graphics, 0);
		mesh.rect(x + ICON_GUTTER, y + ICON_GUTTER, thumbnailSize(), thumbnailSize(), INK);
		mesh.rounded(x + 10.5F, y + 10.5F, 11, 11, 5.5F, .85F, PALE_MINT, 0, 0);
		mesh.line(x + 8, y + 19.5F, x + 23.5F, y + 12.5F, .85F, PALE_MINT);
		mesh.plate(x + 22.5F, y + 11.5F, 2, 2, 1, MINT, MINT);
		mesh.finish();
		return true;
	}

	public static int thumbnailInset() {
		return ICON_GUTTER;
	}

	public static int thumbnailSize() {
		return ICON_SIZE - 2 * ICON_GUTTER;
	}

	/** Shade only the inset thumbnail; the native 32-pixel trigger remains independent of the paint. */
	public static boolean scrim(GuiGraphics graphics, int x, int y, int right, int bottom, int color) {
		if (!isSquare(right - x, bottom - y) || color != 0xA0909090) {
			return false;
		}
		OrbitalGeometry mesh = OrbitalGeometry.widget(graphics, 0);
		mesh.gradient(x + ICON_GUTTER, y + ICON_GUTTER, thumbnailSize(), thumbnailSize(), 0xA8172429, 0xCF101A1F);
		mesh.finish();
		return true;
	}

	/** Exact world-list sprites only; marked arrows and alerts occupy separate lanes so their native layering survives. */
	public static boolean overlay(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height) {
		if (!isSquare(width, height) || !id.getNamespace().equals("minecraft")) {
			return false;
		}
		String path = id.getPath();
		boolean highlighted = path.endsWith("_highlighted");
		switch (path) {
			case "world_list/join", "world_list/join_highlighted" -> play(graphics, x + 16, y + 16, highlighted, false);
			case "world_list/marked_join", "world_list/marked_join_highlighted" ->
				play(graphics, x + 23, y + 16, highlighted, true);
			case "world_list/warning", "world_list/warning_highlighted" -> alert(graphics, x + 9, y + 16, highlighted, false);
			case "world_list/error", "world_list/error_highlighted" -> alert(graphics, x + 9, y + 16, highlighted, true);
			default -> {
				return false;
			}
		}
		return true;
	}

	/** Paint the existing right-side lifecycle marker; NeoForge still owns detection and tooltip rendering. */
	public static boolean experimental(GuiGraphics graphics, ResourceLocation id, int x, int y, int width, int height) {
		if (!isSquare(width, height) || !id.getNamespace().equals("neoforge")
				|| !id.getPath().equals("textures/gui/experimental_warning.png")) {
			return false;
		}
		OrbitalGeometry mesh = OrbitalGeometry.widget(graphics, 0);
		float cx = x + 16F;
		float cy = y + 16F;
		mesh.rounded(cx - 10.5F, cy - 9.5F, 21, 19, 6, .75F, 0x9CFFCC76, INK, INK);
		triangle(graphics, cx, cy - 6.7F, cx - 7, cy + 5.4F, cx + 7, cy + 5.4F, AMBER);
		exclamation(mesh, cx, cy + .6F, .85F, INK);
		mesh.finish();
		return true;
	}

	private static void play(GuiGraphics graphics, float cx, float cy, boolean highlighted, boolean marked) {
		OrbitalGeometry mesh = OrbitalGeometry.widget(graphics, 0);
		float radius = marked ? 6.2F : 10F;
		int accent = highlighted ? MINT : PALE_MINT;
		int body = highlighted ? 0xFF244740 : INK;
		mesh.rounded(cx - radius, cy - radius, 2 * radius, 2 * radius, radius, .8F, accent, body, body);
		float size = marked ? 3.35F : 5.2F;
		triangle(graphics, cx - size * .55F, cy - size, cx - size * .55F, cy + size, cx + size * .9F, cy, accent);
		mesh.finish();
	}

	private static void alert(GuiGraphics graphics, float cx, float cy, boolean highlighted, boolean error) {
		OrbitalGeometry mesh = OrbitalGeometry.widget(graphics, 0);
		int tone = error ? highlighted ? PALE_CORAL : CORAL : highlighted ? PALE_AMBER : AMBER;
		mesh.rounded(cx - 5.8F, cy - 5.8F, 11.6F, 11.6F, error ? 3 : 5.8F, .8F, tone, INK, INK);
		exclamation(mesh, cx, cy, .9F, tone);
		mesh.finish();
	}

	private static void exclamation(OrbitalGeometry mesh, float cx, float cy, float scale, int ink) {
		float width = scale * 1.55F;
		mesh.plate(cx - width * .5F, cy - 3.6F * scale, width, 4.4F * scale, width * .5F, ink, ink);
		mesh.plate(cx - width * .5F, cy + 1.9F * scale, width, width, width * .5F, ink, ink);
	}

	/** Emit a triangle and coverage fringe in native GUI winding, batched with its rounded backing. */
	private static void triangle(GuiGraphics graphics, float ax, float ay, float bx, float by,
			float cx, float cy, int color) {
		float midX = (ax + bx + cx) / 3;
		float midY = (ay + by + cy) / 3;
		float fringe = 1F / (float) Minecraft.getInstance().getWindow().getGuiScale();
		float a = outward(ax - midX, ay - midY, fringe);
		float b = outward(bx - midX, by - midY, fringe);
		float c = outward(cx - midX, cy - midY, fringe);
		float aX = ax + (ax - midX) * a;
		float aY = ay + (ay - midY) * a;
		float bX = bx + (bx - midX) * b;
		float bY = by + (by - midY) * b;
		float cX = cx + (cx - midX) * c;
		float cY = cy + (cy - midY) * c;
		var buffer = graphics.bufferSource().getBuffer(RenderType.gui());
		Matrix4f pose = graphics.pose().last().pose();
		buffer.addVertex(pose, ax, ay, 0).setColor(color);
		buffer.addVertex(pose, bx, by, 0).setColor(color);
		buffer.addVertex(pose, cx, cy, 0).setColor(color);
		buffer.addVertex(pose, cx, cy, 0).setColor(color);
		feather(buffer, pose, ax, ay, bx, by, aX, aY, bX, bY, color);
		feather(buffer, pose, bx, by, cx, cy, bX, bY, cX, cY, color);
		feather(buffer, pose, cx, cy, ax, ay, cX, cY, aX, aY, color);
	}

	private static float outward(float x, float y, float fringe) {
		return fringe / (float) Math.sqrt(x * x + y * y);
	}

	private static void feather(VertexConsumer buffer, Matrix4f pose, float ax, float ay, float bx, float by,
			float outerAx, float outerAy, float outerBx, float outerBy, int color) {
		int clear = color & 0xFFFFFF;
		buffer.addVertex(pose, outerAx, outerAy, 0).setColor(clear);
		buffer.addVertex(pose, outerBx, outerBy, 0).setColor(clear);
		buffer.addVertex(pose, bx, by, 0).setColor(color);
		buffer.addVertex(pose, ax, ay, 0).setColor(color);
	}

	private static boolean isSquare(int width, int height) {
		return width == ICON_SIZE && height == ICON_SIZE;
	}
}
