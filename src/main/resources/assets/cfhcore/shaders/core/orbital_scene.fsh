#version 150

in vec2 sceneUv;
uniform vec4 OrbitView; // Aspect ratio, scene seconds, native title fade, compact layout.
out vec4 fragColor;

const float TAU = 6.28318530718;
const float MISS = 1.0e4;
const float SUN_RADIUS = 0.255;
const float GIANT_RADIUS = 0.515;
const float RING_OUTER = 1.015;
const vec3 CAMERA = vec3(0.0, 0.0, -5.8);
const vec3 VOID = vec3(0.00055, 0.00088, 0.0017);
const vec3 RING_AXIS = vec3(0.314, 0.837, 0.448);

struct Layer {
	float depth;
	float opacity;
	vec3 color;
};

float hash(vec2 p) {
	vec3 q = fract(p.xyx * vec3(0.1031, 0.1137, 0.1379));
	q += dot(q, q.yzx + 19.19);
	return fract((q.x + q.y) * q.z);
}

vec4 cellCorners(vec2 p) {
	return vec4(hash(p), hash(p + vec2(1.0, 0.0)), hash(p + vec2(0.0, 1.0)), hash(p + 1.0));
}

float noise(vec2 p) {
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	vec4 c = cellCorners(floor(p));
	return mix(mix(c.x, c.y, f.x), mix(c.z, c.w, f.x), f.y);
}

float field(vec3 p) {
	vec3 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	vec3 i = floor(p);
	vec2 k = i.xy + vec2(37.0, 17.0) * i.z;
	vec4 c = mix(cellCorners(k), cellCorners(k + vec2(37.0, 17.0)), f.z);
	return mix(mix(c.x, c.y, f.x), mix(c.z, c.w, f.x), f.y);
}

vec3 spin(vec3 p, float angle) {
	float c = cos(angle);
	float s = sin(angle);
	return vec3(c * p.x - s * p.z, p.y, s * p.x + c * p.z);
}

vec3 orbit(float distance, float phase) {
	return distance * vec3(cos(phase), sin(phase) * 0.39, sin(phase) * 0.921);
}

vec3 displayColor(vec3 radiance) {
	return pow(1.0 - exp(-max(radiance, vec3(0.0))), vec3(0.454545));
}

vec3 stars(vec2 p, float scale, float pixel, float sparse, bool opticallyBright) {
	vec2 cell = floor(p * scale);
	float seed = hash(cell);
	if (seed < sparse) {
		return vec3(0.0);
	}
	vec2 pos = vec2(hash(cell + 19.0), hash(cell - 43.0));
	vec2 d = fract(p * scale) - mix(vec2(0.23), vec2(0.77), pos);
	float rarity = pow((seed - sparse) / (1.0 - sparse), 5.0);
	float size = mix(0.026, 0.093, rarity);
	float kernel = max(size, pixel * scale * 0.57);
	float core = 1.0 - smoothstep(kernel * 0.16, kernel * 1.23, length(d));
	float flux = core * (size * size) / (kernel * kernel);
	if (opticallyBright && rarity > 0.65) {
		float rayX = exp(-abs(d.x) * 14.0 - abs(d.y) * 75.0);
		float rayY = exp(-abs(d.y) * 19.0 - abs(d.x) * 90.0);
		flux += (rayX + rayY) * rarity * 0.14;
	}
	vec3 spectral = mix(vec3(0.45, 0.68, 1.0), vec3(1.0, 0.72, 0.44), hash(cell + 84.0));
	return spectral * flux * mix(0.014, opticallyBright ? 0.72 : 0.16, rarity);
}

vec3 skyLight(vec2 view, float pixel, float cycle) {
	// Project the dust through the camera, behind every planet and ring (not over the menu widgets).
	vec2 sky = view + vec2(sin(cycle) * 0.018, cos(cycle) * 0.011);
	vec2 lane = vec2(dot(sky, vec2(0.91, 0.41)), dot(sky, vec2(-0.41, 0.91)));
	lane.y += 0.10 + 0.055 * sin(lane.x * 3.7);
	float broad = exp(-3.4 * abs(lane.y));
	float clouds = noise(lane * vec2(5.0, 10.0));
	float wisps = noise(lane * vec2(15.0, 28.0) + vec2(clouds * 1.3, 0.0));
	float dust = noise(lane * vec2(25.0, 59.0) - vec2(0.0, wisps * 1.6));
	float veil = broad * smoothstep(0.18, 0.86, clouds * 0.64 + wisps * 0.36);
	float laneCore = exp(-13.0 * abs(lane.y + (wisps - 0.5) * 0.05));
	vec3 skyColor = VOID + vec3(0.005, 0.030, 0.041) * veil * (0.23 + 0.77 * dust);
	skyColor += vec3(0.018, 0.074, 0.082) * laneCore * veil * smoothstep(0.28, 0.85, wisps);
	skyColor += stars(sky + vec2(1.3, 0.7), 41.0, pixel, 0.959, true);
	skyColor += stars(sky - vec2(1.9, 0.1), 107.0, pixel, 0.954, false) * (0.58 + veil * 0.54);
	return skyColor;
}

void putLayer(inout Layer nearLayer, inout Layer farLayer, Layer candidate) {
	if (candidate.depth < nearLayer.depth) {
		farLayer = nearLayer;
		nearLayer = candidate;
	} else if (candidate.depth < farLayer.depth) {
		farLayer = candidate;
	}
}

vec3 over(vec3 light, Layer layer) {
	return mix(light, layer.color, layer.opacity);
}

Layer sphere(vec3 ray, vec3 center, float radius, float pixel, out vec3 normal) {
	normal = vec3(0.0);
	float centerDepth = dot(ray, center);
	float aa = max(0.0001, pixel * centerDepth * 0.75);
	vec3 span = cross(ray, center);
	float hitSquared = dot(span, span);
	if (centerDepth <= 0.0 || hitSquared > (radius + aa) * (radius + aa)) {
		return Layer(MISS, 0.0, vec3(0.0));
	}
	float depth = centerDepth - sqrt(max(radius * radius - hitSquared, 0.0));
	normal = normalize(ray * depth - center);
	float opacity = 1.0 - smoothstep(radius - aa, radius + aa, sqrt(hitSquared));
	return Layer(depth, opacity, vec3(0.0));
}

vec3 corona(vec3 ray, float cycle) {
	vec3 span = cross(ray, -CAMERA);
	float r = length(span) / SUN_RADIUS;
	if (r > 6.0) {
		return vec3(0.0);
	}
	float off = max(r - 1.0, 0.0);
	vec3 glow = vec3(0.095, 0.031, 0.011) * exp(-off * 1.95);
	glow += vec3(0.34, 0.055, 0.013) * exp(-off * 13.0);
	if (r > 0.97 && r < 3.3) {
		vec2 n = vec2(-span.y, span.x) / max(length(span), 0.001);
		float warp = 0.09 * off + 0.065 * sin(cycle * 2.0);
		n = mat2(cos(warp), sin(warp), -sin(warp), cos(warp)) * n;
		float stream = noise(n * 4.0 + vec2(5.0, 3.0));
		float fibres = noise(n * 23.0 + off * 0.95 + stream);
		float magnetic = pow(stream, 3.3) * (0.25 + 0.75 * fibres);
		float taper = 1.0 - smoothstep(2.15, 3.3, r);
		glow += vec3(0.55, 0.23, 0.076) * magnetic * exp(-off * (3.55 - 2.6 * stream)) * taper;
	}
	return glow * (1.0 - smoothstep(5.2, 6.0, r));
}

vec3 photosphere(vec3 normal, vec3 ray, float cycle) {
	vec3 p = spin(normal, cycle * 5.0);
	float cells = field(p * 23.0 + field(p * 9.0) * 0.88);
	float granules = field(p * 61.0);
	float weave = smoothstep(0.22, 0.83, cells * 0.83 + granules * 0.17);
	float tide = field(p * 5.7);
	float facula = smoothstep(0.64, 0.83, tide) * smoothstep(0.34, 0.73, cells);
	float cold = smoothstep(0.26, 0.69, tide) * smoothstep(0.26, 0.39, cells);
	float mu = clamp(-dot(normal, ray), 0.0, 1.0);
	vec3 rim = vec3(1.9, 0.42, 0.084);
	vec3 core = vec3(4.5, 2.2, 0.82);
	return mix(rim, core, sqrt(mu)) * (0.79 + 0.53 * weave + 0.36 * facula - 0.12 * cold);
}

vec3 airGlow(vec3 ray, vec3 world, float radius, vec3 atmosphere, float pixel) {
	vec3 center = world - CAMERA;
	float depth = dot(ray, center);
	vec3 tangent = ray * depth - center;
	float d = length(tangent);
	float top = radius * 1.15 + pixel * depth;
	if (d > top || d < radius * 0.78) {
		return vec3(0.0);
	}
	float grazingSun = max(dot(tangent / d, normalize(-world)) + 0.32, 0.0);
	float extinction = exp(-max(0.0, d - radius) / max(radius * 0.032, pixel * depth * 0.8));
	return atmosphere * extinction * grazingSun * (1.0 - smoothstep(radius * 1.08, top, d));
}

vec3 giantMaterial(vec3 normal, float cycle) {
	vec3 axis = normalize(RING_AXIS);
	vec3 axial = normalize(cross(axis, vec3(0.0, 0.0, 1.0)));
	vec3 p = vec3(dot(normal, axial), dot(normal, axis), dot(normal, cross(axial, axis)));
	p = spin(p, cycle * 4.0 + p.y * 0.24);
	float eddies = field(p * vec3(4.0, 8.0, 4.0));
	float ribbons = field(p * vec3(8.0, 44.0, 8.0));
	float fine = field(p * vec3(17.0, 79.0, 17.0));
	float latitude = p.y + (eddies - 0.5) * 0.18;
	float band = 0.5 + 0.5 * sin(29.0 * latitude + ribbons * 1.15 + sin(latitude * 8.0) * 1.6);
	float cloud = clamp(0.15 + band * 0.60 + ribbons * 0.24 + fine * 0.13, 0.0, 1.0);
	vec3 caramel = vec3(0.32, 0.115, 0.054);
	vec3 chalk = vec3(0.94, 0.67, 0.37);
	vec3 color = mix(caramel, chalk, cloud);
	color = mix(color, vec3(0.31, 0.46, 0.47), 0.58 * smoothstep(0.40, 0.91, abs(p.y)));
	// Shear a local storm into the same latitude flow instead of stamping a flat spot on the disc.
	const vec3 stormAxis = vec3(0.52, 0.36, 0.7746);
	if (dot(p, stormAxis) > 0.958) {
		vec3 across = normalize(cross(vec3(0.0, 1.0, 0.0), stormAxis));
		vec2 curl = vec2(dot(p, across) * 4.6, dot(p, cross(stormAxis, across)) * 8.0);
		float distance = length(curl);
		float swirl = 0.5 + 0.5 * sin(distance * 22.0 + 2.1 * atan(curl.y, curl.x + 0.0001));
		float envelope = 1.0 - smoothstep(0.55, 1.10, distance);
		color = mix(color, mix(vec3(0.44, 0.14, 0.105), chalk, swirl * 0.55), envelope * 0.73);
	}
	return color;
}

vec3 rockyMaterial(vec3 p, int kind, out float ocean, out float clouds) {
	float large = field(p * 3.7);
	float mids = field(p * 9.5 + large * 0.8);
	float grains = field(p * 29.0);
	float terrain = 0.63 * large + 0.24 * mids + 0.13 * grains;
	clouds = 0.0;
	ocean = 0.0;
	if (kind == 2) {
		float land = smoothstep(0.48, 0.515, terrain);
		float dry = smoothstep(0.53, 0.73, terrain);
		float ice = smoothstep(0.71, 0.91, abs(p.y) + (mids - 0.55) * 0.28);
		ocean = (1.0 - land) * (1.0 - ice);
		vec3 stone = mix(vec3(0.083, 0.21, 0.13), vec3(0.49, 0.25, 0.102), dry);
		vec3 sea = mix(vec3(0.011, 0.075, 0.19), vec3(0.03, 0.27, 0.36), smoothstep(0.39, 0.51, terrain));
		vec3 wind = spin(p, 0.37 + p.y * 0.22);
		float shear = field(wind * vec3(5.3, 14.0, 6.2)) * 0.66 + field(wind * 35.0) * 0.34;
		clouds = smoothstep(0.47, 0.76, shear) * 0.92;
		return mix(mix(sea, stone, land), vec3(0.77, 0.84, 0.91), max(clouds, ice));
	}
	if (kind == 1) {
		return mix(vec3(0.22, 0.049, 0.021), vec3(0.69, 0.24, 0.105), smoothstep(0.22, 0.78, terrain));
	}
	if (kind == 3) {
		return mix(vec3(0.07, 0.22, 0.29), vec3(0.40, 0.68, 0.76), smoothstep(0.25, 0.85, terrain));
	}
	return mix(vec3(0.075, 0.059, 0.045), vec3(0.46, 0.37, 0.27), smoothstep(0.27, 0.78, terrain));
}

void drawPlanet(vec3 ray, vec3 world, float radius, float pixel, float cycle, int kind, vec3 atmosphere,
		inout vec3 light, inout Layer nearLayer, inout Layer farLayer) {
	vec3 center = world - CAMERA;
	vec3 n;
	Layer body = sphere(ray, center, radius, pixel, n);
	if (kind != 0 && kind != 5) {
		light += airGlow(ray, world, radius, atmosphere, pixel);
	}
	if (body.depth >= farLayer.depth) {
		return;
	}
	vec3 hit = CAMERA + ray * body.depth;
	vec3 toSun = normalize(-hit);
	float insolation = dot(n, toSun);
	float range = max(length(world), 0.8);
	float diffuse = max(insolation, 0.0) * clamp(2.55 / (range * range), 0.54, 1.48);
	float rim = pow(clamp(1.0 + dot(n, ray), 0.0, 1.0), 4.0);
	float solarRim = max(insolation + 0.24, 0.0);
	if (kind == 4) {
		vec3 material = giantMaterial(n, cycle);
		// A small reflected fill preserves the cloud bands on the side facing away from the star.
		float reflected = max(0.0, dot(n, vec3(-0.64, -0.25, -0.72)));
		float scatter = smoothstep(-0.48, 0.25, insolation);
		float transmission = 1.0;
		vec3 axis = normalize(RING_AXIS);
		float solarIncidence = dot(axis, toSun);
		if (insolation > 0.0 && abs(solarIncidence) > 0.025) {
			vec3 offset = hit - world;
			float ringDepth = -dot(axis, offset) / solarIncidence;
			if (ringDepth > 0.0) {
				float ringRadius = length(offset + ringDepth * toSun);
				float band = smoothstep(0.54, 0.60, ringRadius) * (1.0 - smoothstep(0.965, RING_OUTER, ringRadius));
				transmission -= 0.58 * band * smoothstep(0.012, 0.032, abs(ringRadius - 0.793));
			}
		}
		body.color = material * (0.022 + reflected * 0.039 + diffuse * transmission);
		body.color += vec3(0.097, 0.051, 0.024) * scatter + atmosphere * rim * (0.06 + solarRim * 3.3);
	} else {
		float ocean;
		float clouds;
		vec3 p = spin(n, cycle * (kind == 2 ? 5.0 : 3.0) + float(kind));
		vec3 material = rockyMaterial(p, kind, ocean, clouds);
		float glint = pow(max(dot(n, normalize(toSun - ray)), 0.0), 39.0);
		body.color = material * (0.017 + diffuse) + atmosphere * rim * (0.03 + solarRim * 3.1);
		body.color += vec3(0.30, 0.57, 0.63) * glint * ocean * (1.0 - clouds) * max(insolation, 0.0);
	}
	putLayer(nearLayer, farLayer, body);
}

Layer drawRings(vec3 ray, vec3 giant, float pixel) {
	vec3 center = giant - CAMERA;
	vec3 span = cross(ray, center);
	if (dot(span, span) > (RING_OUTER + 0.025) * (RING_OUTER + 0.025)) {
		return Layer(MISS, 0.0, vec3(0.0));
	}
	vec3 axis = normalize(RING_AXIS);
	float incidence = dot(axis, ray);
	if (abs(incidence) < 0.025) {
		return Layer(MISS, 0.0, vec3(0.0));
	}
	float t = dot(axis, center) / incidence;
	vec3 offset = t * ray - center;
	float r = length(offset);
	float aa = clamp(t * pixel * 0.75 / abs(incidence), 0.0012, 0.022);
	if (t <= 0.0 || r < 0.54 - aa || r > RING_OUTER + aa) {
		return Layer(MISS, 0.0, vec3(0.0));
	}
	float edge = smoothstep(0.543 - aa, 0.565 + aa, r) * (1.0 - smoothstep(RING_OUTER - aa, RING_OUTER + aa, r));
	float division = 1.0 - smoothstep(0.009, 0.017 + aa, abs(r - 0.793));
	float inlet = 1.0 - smoothstep(0.003, 0.007 + aa, abs(r - 0.914));
	float ribbons = sin(r * 151.0) * (1.0 - smoothstep(0.4, 1.7, aa * 151.0));
	float grains = sin(r * 415.0 + cos(r * 66.0)) * (1.0 - smoothstep(0.4, 1.7, aa * 415.0));
	float strata = clamp(0.69 + 0.11 * ribbons + 0.045 * grains + 0.16 * sin(r * 38.0), 0.0, 1.0);
	vec3 toSun = normalize(-giant - offset);
	float toward = dot(-offset, toSun);
	float shadow = toward > 0.0 ? 1.0 - smoothstep(GIANT_RADIUS - 0.025, GIANT_RADIUS + 0.04,
		length(cross(offset, toSun))) : 0.0;
	float glint = 0.5 + 0.5 * dot(offset / r, normalize(-giant));
	vec3 inner = vec3(0.50, 0.285, 0.145);
	vec3 outer = vec3(0.27, 0.35, 0.35);
	vec3 color = mix(inner, outer, smoothstep(0.69, 1.0, r)) * (0.36 + glint * 0.66) * (1.0 - shadow * 0.96);
	float density = edge * strata * (1.0 - division * 0.96) * (1.0 - inlet * 0.56);
	return Layer(t, clamp(density * 0.89, 0.0, 0.83), color);
}

vec4 loadingHorizon(vec2 uv, float aspect, float seconds, float opacity) {
	// A close orbital pass: a curved, backlit planet and moving cloud bands. Keep the status rail in shadow.
	float cycle = seconds * TAU / 240.0;
	vec2 p = (uv - vec2(0.73, 0.34)) * vec2(aspect, 1.0);
	float flatten = max(aspect, 1.0);
	float curve = p.x / flatten;
	float height = p.y - 0.42 * curve * curve;
	float aa = max(fwidth(height), 0.001);
	float land = smoothstep(-aa, aa, height);
	vec3 light = skyLight(p + vec2(0.52, -0.36), max(fwidth(p.x), fwidth(p.y)), cycle);
	float sunward = exp(-2.7 * abs(p.x - 0.21));
	float air = exp(-max(-height, 0.0) * 24.0);
	float rim = exp(-abs(height) / max(aa, 0.0026));
	light += vec3(0.019, 0.095, 0.147) * air * (0.36 + sunward * 0.88);
	vec2 surface = vec2(p.x * 3.1 + 0.32 * sin(cycle), sqrt(max(height, 0.0)) * 6.2);
	float relief = noise(surface * 2.3) * 0.65 + noise(surface * 5.9 + 7.0) * 0.35;
	float cloud = smoothstep(0.43, 0.76, relief + 0.14 * sin(surface.y * 4.3 + surface.x));
	vec3 planet = vec3(0.0011, 0.0033, 0.0052);
	planet += (vec3(0.010, 0.034, 0.057) + cloud * vec3(0.054, 0.10, 0.13))
		* exp(-max(height, 0.0) * 7.5) * (0.31 + sunward * 0.69);
	light = mix(light, planet, land) + vec3(0.16, 0.40, 0.56) * rim * (0.4 + sunward * 0.6);
	float rail = smoothstep(0.44, 0.86, uv.y) * (1.0 - smoothstep(0.21, 0.70, uv.x));
	light *= 1.0 - 0.48 * rail;
	return vec4(displayColor(light), opacity);
}

void main() {
	if (OrbitView.w > 2.5) {
		fragColor = loadingHorizon(sceneUv, OrbitView.x, OrbitView.y, OrbitView.z);
		return;
	}
	if (OrbitView.w > 1.5) {
		// Composite over the game's own blur. Dot pitch follows canvas pixels, not framebuffer resolution.
		vec2 uv = sceneUv - 0.5;
		float vignette = smoothstep(0.24, 0.77, length(uv * vec2(1.07, 0.94)));
		vec2 grid = (sceneUv * vec2(OrbitView.x, 1.0)) * OrbitView.y / 7.0;
		vec2 cell = fract(grid) - 0.5;
		float aa = clamp(fwidth(grid.y) * 0.5, 0.011, 0.16);
		float dotMask = 1.0 - smoothstep(0.135 - aa, 0.135 + aa, length(cell));
		float alpha = mix(0.52, 0.84, vignette);
		vec3 tint = mix(vec3(0.0, 0.173, 0.216), vec3(0.012, 0.034, 0.043), vignette);
		fragColor = vec4(mix(tint, vec3(1.0), dotMask * (0.0353 / alpha)), alpha);
		return;
	}
	if (OrbitView.z <= 0.0) {
		fragColor = vec4(displayColor(VOID), 1.0);
		return;
	}
	float aspect = OrbitView.x;
	float compact = OrbitView.w;
	float cycle = OrbitView.y * (TAU / 240.0);
	float wide = smoothstep(1.35, 2.45, aspect);
	float compactWide = smoothstep(1.08, 1.65, aspect);
	vec2 compactAnchor = mix(vec2(0.555, 0.147), vec2(0.765, 0.231), compactWide);
	vec2 anchor = mix(vec2(mix(0.625, 0.655, wide), 0.306), compactAnchor, compact);
	float focal = mix(1.46, 1.69, wide) * clamp(aspect / 1.40, 0.58, 1.0) * (1.0 - compact * compactWide * 0.18);
	// A restrained camera drift keeps the ringed foreground in the visible part of the title composition.
	vec2 drift = vec2(sin(cycle) * 0.048, (1.0 - cos(cycle)) * 0.024);
	vec2 view = (sceneUv - anchor) * vec2(aspect, -1.0) + drift;
	float pixel = max(fwidth(view.x), fwidth(view.y));
	vec3 ray = normalize(vec3(view, focal));
	vec3 light = skyLight(view - drift * 0.76, pixel, cycle);
	light += corona(ray, cycle);
	pixel /= focal;

	Layer nearLayer = Layer(MISS, 0.0, vec3(0.0));
	Layer farLayer = nearLayer;
	vec3 n;
	Layer sun = sphere(ray, -CAMERA, SUN_RADIUS, pixel, n);
	if (sun.depth < MISS) {
		sun.color = photosphere(n, ray, cycle);
		putLayer(nearLayer, farLayer, sun);
	}

	vec3 small = orbit(0.49, 1.77 + cycle * 7.0);
	vec3 rust = orbit(0.92, -2.33 + cycle * 4.0);
	vec3 blue = orbit(1.43, -2.77 + cycle * 3.0);
	vec3 moon = blue + orbit(0.198, 2.16 + cycle * 12.0);
	vec3 giant = orbit(2.35, -1.34 + 0.11 * sin(cycle));
	vec3 ice = orbit(3.10, 1.11 + cycle);
	drawPlanet(ray, small, 0.038, pixel, cycle, 0, vec3(0.0), light, nearLayer, farLayer);
	drawPlanet(ray, rust, 0.082, pixel, cycle, 1, vec3(0.15, 0.035, 0.013), light, nearLayer, farLayer);
	drawPlanet(ray, blue, 0.158, pixel, cycle, 2, vec3(0.032, 0.24, 0.52), light, nearLayer, farLayer);
	drawPlanet(ray, moon, 0.029, pixel, cycle, 5, vec3(0.0), light, nearLayer, farLayer);
	drawPlanet(ray, giant, GIANT_RADIUS, pixel, cycle, 4, vec3(0.24, 0.118, 0.042), light, nearLayer, farLayer);
	drawPlanet(ray, ice, 0.099, pixel, cycle, 3, vec3(0.032, 0.15, 0.22), light, nearLayer, farLayer);
	Layer ring = drawRings(ray, giant, pixel);

	if (ring.depth > farLayer.depth) {
		light = over(light, ring);
	}
	light = over(light, farLayer);
	if (ring.depth > nearLayer.depth && ring.depth <= farLayer.depth) {
		light = over(light, ring);
	}
	light = over(light, nearLayer);
	if (ring.depth <= nearLayer.depth) {
		light = over(light, ring);
	}

	float clearControls = mix(0.40, 1.0, smoothstep(0.04, 0.57, sceneUv.x));
	float vignette = 1.0 - 0.30 * smoothstep(0.38, 0.87, length(sceneUv - vec2(0.62, 0.46)));
	float footer = 1.0 - 0.55 * smoothstep(0.82, 1.0, sceneUv.y);
	vec3 graded = VOID + max(light - VOID, vec3(0.0)) * clearControls * vignette * footer;
	fragColor = vec4(displayColor(mix(VOID, graded, OrbitView.z)), 1.0);
}
