package com.onehumanawa.cfhcore.content.gui.client;

import net.minecraft.util.Mth;

/** Pixel-scaled GUI shapes shared by the buffered and immediate rendering paths. */
abstract class OrbitalMesh {
	private static final Corner[] SMALL_ARC = perimeter(0F, .5F, .8660254F, 1F);
	private static final Corner[] LARGE_ARC = perimeter(0F, .1950903F, .3826834F, .5555702F, .7071068F,
		.8314696F, .9238795F, .9807853F, 1F);
	private static final float[] SMALL_GLOW = circle(16);
	private static final float[] LARGE_GLOW = circle(32);

	private final float pixel;

	OrbitalMesh(float pixel) {
		this.pixel = pixel;
	}

	abstract void vertex(float x, float y, int color);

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
		float half = Math.min(w, h) * .5F;
		float r = Mth.clamp(radius, 0, half);
		float feather = Math.min(half * .6F, .8F * pixel);
		float border = Math.min(half, Math.max(0, stroke));
		boolean outlined = border > 0;
		boolean filled = border < half && ((top | bottom) >>> 24) != 0;
		Corner[] arc = r > 5 ? LARGE_ARC : SMALL_ARC;
		float inner = Math.max(r, border);
		float right = x + w;
		float bottomY = y + h;
		int middle = filled ? shade(top, bottom, .5F) : 0;

		// Each sample is the end of one segment and the start of the next. Keep its three rims in locals.
		float ax = 0, ay = 0, fx = 0, fy = 0, ix = 0, iy = 0;
		int outerColor = 0, innerColor = 0;
		for (int i = 0; i < arc.length; i++) {
			Corner corner = arc[i];
			float bx = corner.x(x, right, r, r);
			float by = corner.y(y, bottomY, r, r);
			float gx = corner.x(x, right, r, r + feather);
			float gy = corner.y(y, bottomY, r, r + feather);
			float jx = outlined ? corner.x(x, right, inner, inner - border) : bx;
			float jy = outlined ? corner.y(y, bottomY, inner, inner - border) : by;
			int fill = shade(top, bottom, (jy - y) / h);
			int rim = outlined ? edge : fill;
			if (i != 0) {
				vertex(fx, fy, outerColor & 0xFFFFFF);
				vertex(gx, gy, rim & 0xFFFFFF);
				vertex(bx, by, rim);
				vertex(ax, ay, outerColor);
				if (outlined) {
					vertex(ax, ay, edge);
					vertex(bx, by, edge);
					vertex(jx, jy, edge);
					vertex(ix, iy, edge);
				}
				if (filled) {
					vertex(x + w * .5F, y + h * .5F, middle);
					vertex(ix, iy, innerColor);
					vertex(jx, jy, fill);
					vertex(jx, jy, fill);
				}
			}
			ax = bx;
			ay = by;
			fx = gx;
			fy = gy;
			ix = jx;
			iy = jy;
			outerColor = rim;
			innerColor = fill;
		}
	}

	/** Orient the normalized samples once, including a final copy of the first sample to close the path. */
	private static Corner[] perimeter(float... samples) {
		int steps = samples.length;
		var path = new Corner[steps * 4 + 1];
		for (int i = 0; i < steps; i++) {
			float a = samples[i];
			float b = samples[steps - 1 - i];
			path[i] = new Corner(a, b, false, false);
			path[steps + i] = new Corner(b, a, false, true);
			path[2 * steps + i] = new Corner(a, b, true, true);
			path[3 * steps + i] = new Corner(b, a, true, false);
		}
		path[path.length - 1] = path[0];
		return path;
	}

	private record Corner(float u, float v, boolean right, boolean bottom) {
		float x(float left, float end, float radius, float span) {
			float offset = radius - u * span;
			return right ? end - offset : left + offset;
		}

		float y(float top, float end, float radius, float span) {
			float offset = radius - v * span;
			return bottom ? end - offset : top + offset;
		}
	}

	static int shade(int top, int bottom, float t) {
		if (top == bottom) {
			return top;
		}
		int color = 0;
		for (int shift = 0; shift <= 24; shift += 8) {
			color |= Math.round(Mth.lerp(t, (top >>> shift) & 255, (bottom >>> shift) & 255)) << shift;
		}
		return color;
	}

	/** Same winding as gradient, with horizontal falloff for open-ended bands of light. */
	public void horizontal(float x, float y, float w, float h, int left, int right) {
		if (w <= 0 || h <= 0 || ((left | right) >>> 24) == 0) {
			return;
		}
		vertex(x, y, left);
		vertex(x, y + h, left);
		vertex(x + w, y + h, right);
		vertex(x + w, y, right);
	}

	/** Linear radial falloff. Keep the zero-alpha perimeter at the source hue to avoid dark fringes. */
	public void glow(float cx, float cy, float rx, float ry, int color) {
		if (rx <= 0 || ry <= 0 || (color >>> 24) == 0) {
			return;
		}
		int clear = color & 0xFFFFFF;
		float ax = cx + rx;
		float ay = cy;
		float[] circle = Math.max(rx, ry) > 48 ? LARGE_GLOW : SMALL_GLOW;
		for (int i = 0; i < circle.length; i += 2) {
			float bx = cx + circle[i] * rx;
			float by = cy - circle[i + 1] * ry;
			vertex(cx, cy, color);
			vertex(ax, ay, clear);
			vertex(bx, by, clear);
			vertex(bx, by, clear);
			ax = bx;
			ay = by;
		}
	}

	private static float[] circle(int steps) {
		float[] points = new float[steps * 2];
		for (int i = 1; i < steps; i++) {
			float angle = i * (Mth.TWO_PI / steps);
			points[2 * i - 2] = Mth.cos(angle);
			points[2 * i - 1] = Mth.sin(angle);
		}
		points[points.length - 2] = 1;
		return points;
	}

	/** A luminous filament with transparent ends and at least one physical pixel of coverage. */
	public void beam(float x, float cy, float width, float weight, int color) {
		if (width <= 0 || weight <= 0 || (color >>> 24) == 0) {
			return;
		}
		float h = Math.max(pixel, weight);
		float half = width * .5F;
		int clear = color & 0xFFFFFF;
		horizontal(x, cy - h * .5F, half, h, clear, color);
		horizontal(x + half, cy - h * .5F, half, h, color, clear);
	}

	/** Adjacent slices share the same base color at their seam, fading to transparent at the top. */
	public void shaft(float left, float right, float top, float baseLeft, float baseRight, float bottom, int a, int b) {
		if (bottom <= top || ((a | b) >>> 24) == 0) {
			return;
		}
		vertex(left, top, a & 0xFFFFFF);
		vertex(baseLeft, bottom, a);
		vertex(baseRight, bottom, b);
		vertex(right, top, b & 0xFFFFFF);
	}

	public void line(float x1, float y1, float x2, float y2, float weight, int color) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		float length = (float) Math.sqrt(dx * dx + dy * dy);
		if (length <= 0 || weight <= 0 || (color >>> 24) == 0) {
			return;
		}
		float offset = Math.max(pixel, weight) / (2 * length);
		float nx = -dy * offset;
		float ny = dx * offset;
		vertex(x1 - nx, y1 - ny, color);
		vertex(x1 + nx, y1 + ny, color);
		vertex(x2 + nx, y2 + ny, color);
		vertex(x2 - nx, y2 - ny, color);
	}
}
