#version 150

in vec2 sceneUv;
uniform vec4 OrbitView; // Aspect ratio, scene seconds (pause: dot pitch), fade, render mode.
uniform float OrbitIntro; // Normalized title time. The other scenes are independent of startup.
out vec4 fragColor;

const float TAU = 6.28318530718;
const vec3 VOID = vec3(0.00032, 0.00043, 0.00069);

float hash(vec2 p) {
	vec3 q = fract(p.xyx * vec3(0.1031, 0.1137, 0.1379));
	q += dot(q, q.yzx + 19.19);
	return fract((q.x + q.y) * q.z);
}

vec4 corners(vec2 p) {
	return vec4(hash(p), hash(p + vec2(1.0, 0.0)), hash(p + vec2(0.0, 1.0)), hash(p + 1.0));
}

float noise(vec2 p) {
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	vec4 c = corners(floor(p));
	return mix(mix(c.x, c.y, f.x), mix(c.z, c.w, f.x), f.y);
}

vec3 displayColor(vec3 radiance) {
	// Soft highlight shoulder keeps stellar and cloud cores from flattening to solid white.
	return pow(1.0 - exp(-max(radiance, vec3(0.0))), vec3(0.454545));
}

vec3 starlight(vec2 p, float scale, float pixel, float sparse, float exposure) {
	vec2 cell = floor(p * scale);
	float seed = hash(cell);
	if (seed <= sparse) {
		return vec3(0.0);
	}
	vec2 offset = vec2(hash(cell + 17.0), hash(cell - 51.0));
	vec2 d = fract(p * scale) - mix(vec2(0.24), vec2(0.76), offset);
	float magnitude = (seed - sparse) / (1.0 - sparse);
	float rare = pow(magnitude, 5.0);
	float width = mix(0.034, 0.074, rare);
	float footprint = max(width, pixel * scale * 0.61);
	float radius = length(d);
	float core = 1.0 - smoothstep(0.19, 1.21, radius / footprint);
	float halo = rare * rare * 0.07 * (1.0 - smoothstep(0.0, 0.22, radius));
	float flux = core * pow(width / footprint, 2.0) + halo;
	vec3 spectrum = mix(vec3(0.60, 0.76, 1.0), vec3(1.0, 0.80, 0.61), offset.y);
	return spectrum * flux * exposure * mix(0.035, 1.0, rare);
}

vec3 skyLight(vec2 p, float pixel) {
	// Integrated starlight behind overlapping dust filaments, rather than an emissive nebula ribbon.
	vec2 lane = vec2(dot(p, vec2(0.844, 0.536)), dot(p, vec2(-0.536, 0.844)));
	float warped = noise(lane * vec2(3.7, 7.9) + 12.0);
	lane.y += (warped - 0.5) * 0.106 + 0.025 * sin(lane.x * 5.1);
	vec2 texture = lane * vec2(11.0, 22.0);
	float lumps = noise(texture + warped * 0.83);
	float knots = noise(texture * 2.43 + lumps * 0.91);
	float flecks = noise(texture * 5.37 - knots * 0.72);
	float dust = 0.57 * lumps + 0.30 * knots + 0.13 * flecks;
	float depth = exp(-abs(lane.y) * 8.0);
	float bulge = exp(-pow(abs(lane.x + 0.27) * 1.53, 2.0));
	float broad = exp(-abs(lane.y) * (4.4 - bulge * 1.1));
	float riftA = exp(-abs(lane.y + 0.024 + (lumps - 0.5) * 0.091) * 31.0);
	float riftB = exp(-abs(lane.y - 0.049 + (warped - 0.5) * 0.14) * 21.0);
	float curtain = smoothstep(0.37, 0.66, dust) * min(1.0, 0.91 * riftA + 0.65 * riftB);
	float transmission = exp(-4.9 * curtain);
	float clusters = 0.30 + 0.70 * smoothstep(0.23, 0.76, 0.32 * warped + 0.52 * lumps + 0.16 * flecks);
	vec3 scattered = vec3(0.015, 0.021, 0.033) * broad * clusters * (0.35 + 0.65 * bulge);
	vec3 core = mix(vec3(0.052, 0.058, 0.083), vec3(0.175, 0.113, 0.075), bulge * 0.78);
	core *= depth * clusters * (0.43 + 0.57 * bulge);
	vec3 sky = VOID + scattered * (0.46 + 0.54 * transmission) + core * transmission;
	sky += starlight(p + vec2(2.8, 0.1), 47.0, pixel, 0.950, 0.88);
	sky += starlight(p - vec2(0.2, 3.1), 112.0, pixel, 0.913, 0.64);
	sky += starlight(lane + vec2(3.2, -2.4), 176.0, pixel, 0.74, 0.79) * depth * transmission;
	return sky;
}

// Schwarzschild units (GM/c^2): the horizon is at r=2, the light orbit at r=3, and the thin disk starts at r=6.
const float SHADOW = 5.19615242; // 3 * sqrt(3), the critical impact parameter.
const float DISK_OUTER = 28.0;
const float STEP = 0.075;

float volumeNoise(vec3 p) {
	vec3 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	vec3 i = floor(p);
	vec2 k = i.xy + vec2(37.0, 17.0) * i.z;
	vec4 c = mix(corners(k), corners(k + vec2(37.0, 17.0)), f.z);
	return mix(mix(c.x, c.y, f.x), mix(c.z, c.w, f.x), f.y);
}

// Advect wrapped turbulence on the disk surface. Differently rotating bands suggest shear without
// a time discontinuity at the clock wrap. The disk fades out naturally; there is no hard outer rim.
vec4 gasLight(float u, vec3 radial, vec3 tangent, float impact, float cycle) {
	float r = 1.0 / u;
	float phi = atan(radial.z, radial.x);
	float logR = log(r / 6.0);
	float swirl = phi + 2.7 * logR;
	vec2 flow = vec2(cos(swirl + cycle), sin(swirl + cycle));
	vec2 ripple = vec2(cos(swirl + 2.0 * cycle), sin(swirl + 2.0 * cycle));
	float eddy = volumeNoise(vec3(flow * 4.3, logR * 4.0));
	float wisps = volumeNoise(vec3(flow * 8.0 + ripple * 0.9, logR * 12.6 + eddy));
	float knots = volumeNoise(vec3(flow * 14.0 + ripple * 1.8, logR * 32.0 + 1.8 * wisps));
	float threads = volumeNoise(vec3(flow * 20.0 + ripple, r * 6.7 + knots * 1.8));
	float gas = 0.35 * eddy + 0.28 * wisps + 0.22 * knots + 0.15 * threads;

	// Circular orbits in the local static frame. The photon leaves along -tangent, toward the camera.
	float speed = inversesqrt(r - 2.0);
	float gravity = sqrt(1.0 - 2.0 * u);
	vec3 orbital = vec3(-radial.z, 0.0, radial.x);
	float toward = -dot(tangent, orbital) * min(impact * u * gravity, 1.0);
	float shift = gravity * sqrt(1.0 - speed * speed) / (1.0 - speed * toward);
	float beaming = shift * shift * shift;
	float depth = smoothstep(6.0, 6.65, r) * (1.0 - smoothstep(16.0 + 3.5 * eddy, DISK_OUTER, r));
	float heat = clamp(pow(7.2 * u, 0.78) * shift, 0.0, 1.4);
	vec3 spectrum = mix(vec3(1.0, 0.18, 0.034), vec3(1.0, 0.78, 0.50), smoothstep(0.20, 0.94, heat));
	spectrum = mix(spectrum, vec3(0.91, 0.95, 1.0), smoothstep(0.94, 1.37, heat) * 0.82);
	float flux = 4.9 * pow(7.4 * u, 2.7) * beaming * depth;
	flux *= 0.28 + 1.49 * smoothstep(0.20, 0.76, gas) + 0.17 * threads;
	return vec4(spectrum * flux, depth * mix(0.85, 0.995, smoothstep(0.24, 0.70, gas)));
}

vec3 blackHole(vec2 p, vec2 skyOrigin, float shadowSize, float pixel, float tilt, float cycle) {
	float distance = length(p);
	vec2 along = p / max(distance, 0.00001);
	float impact = max(SHADOW * distance / shadowSize, 0.01);
	// The far field uses the second-order weak-deflection expansion instead of marching empty space.
	float bend = 4.0 / impact + (TAU * 15.0 / 8.0) / (impact * impact);
	vec3 radiance = vec3(0.0);
	float transmittance = 1.0;
	bool captured = false;

	if (impact < 32.0) {
		// Each photon's orbit stays in the plane of the observer, the hole and this pixel.
		vec3 observer = vec3(0.0, sin(tilt), cos(tilt));
		vec3 across = vec3(along.x, along.y * observer.z, -along.y * observer.y);
		float crossing = atan(observer.y, -across.y);
		vec2 plane = vec2(cos(crossing), sin(crossing));
		float u = 0.0;
		float velocity = 1.0 / impact;
		float accel = 0.0;
		float angle = 0.0;

		// Trace backwards from a distant observer. In reciprocal radius, Schwarzschild null rays
		// satisfy u'' + u = 3u^2. Velocity Verlet preserves the near-critical path much better than Euler.
		// The plane crossing is solved separately so a narrow image of the disk cannot skip a step.
		for (int step = 0; step < 162; ++step) {
			float next = u + STEP * (velocity + 0.5 * STEP * accel);
			float nextAccel = next * (3.0 * next - 1.0);
			float nextVelocity = velocity + 0.5 * STEP * (accel + nextAccel);
			if (angle + STEP >= crossing) {
				float s = clamp((crossing - angle) / STEP, 0.0, 1.0);
				float hit = u + STEP * s * (velocity + 0.5 * STEP * s * accel);
				if (hit > 1.0 / DISK_OUTER && hit < 1.0 / 6.0) {
					vec3 radial = observer * plane.x + across * plane.y;
					vec3 tangent = -observer * plane.y + across * plane.x;
					vec4 gas = gasLight(hit, radial, tangent, impact, cycle);
					radiance += transmittance * gas.rgb;
					transmittance *= 1.0 - gas.a;
					if (transmittance < 0.008) {
						return radiance;
					}
				}
				crossing += 0.5 * TAU;
				plane = -plane;
			}
			if (next <= 0.0) {
				float escape = angle + STEP * u / (u - next) - 0.5 * TAU;
				bend = mix(escape, bend, smoothstep(29.5, 32.0, impact));
				break;
			}
			if (next >= 0.5 || step == 161) {
				captured = true;
				break;
			}
			u = next;
			velocity = nextVelocity;
			accel = nextAccel;
			angle += STEP;
		}
	}

	if (!captured) {
		// The ray's far-side direction refracts the background; smear subpixel stars close to the critical curve.
		vec2 skyRay = skyOrigin - along * (0.43 * sin(bend));
		float footprint = pixel * mix(2.8, 1.0, smoothstep(5.3, 12.0, impact));
		radiance += transmittance * skyLight(skyRay, footprint) * mix(0.62, 1.0, smoothstep(5.1, 7.0, impact));
	}
	return radiance;
}

vec2 rotate(vec2 p, float angle) {
	float c = cos(angle);
	float s = sin(angle);
	return mat2(c, s, -s, c) * p;
}

// Angular subdivisions stay attached to the apparent orbit while the camera pulls back.
vec3 orbitScale(vec2 p, float size, float pixel, float phase) {
	float r = length(p);
	float d = r - size * 2.04;
	if (abs(d) > 0.035) {
		return vec3(0.0);
	}
	vec2 axis = p / max(r, pixel);
	float arc = smoothstep(0.36, 0.55, abs(axis.y)) * (1.0 - smoothstep(0.92, 0.985, abs(axis.y)));
	float angle = atan(p.y, p.x) / TAU + 0.5;
	float stepIndex = angle * 144.0;
	float mainTick = 1.0 - step(0.5, mod(floor(stepIndex + 0.5), 6.0));
	float offset = abs(fract(stepIndex + 0.5) - 0.5) * r * TAU / 144.0;
	float tick = (1.0 - smoothstep(0.0, pixel * 1.25, offset))
		* step(0.003, d) * (1.0 - smoothstep(0.007, 0.007 + pixel, d - mainTick * 0.008));
	float track = 1.0 - smoothstep(0.0, pixel * 1.2, abs(d));
	float sweep = smoothstep(0.11, 0.92, phase);
	float light = 1.0 - smoothstep(0.0, 0.08, abs(fract(angle * 2.0 - sweep + 0.5) - 0.5));
	float intensity = arc * (track * 0.37 + tick * (0.49 + mainTick * 0.36));
	return mix(vec3(0.40, 0.85, 1.0), vec3(1.0, 0.72, 0.40), light) * intensity * (0.68 + light);
}

void main() {
	bool loading = OrbitView.w > 2.5;
	if (!loading && OrbitView.w > 1.5) {
		// Composite over the game's own blur. Dot pitch follows canvas pixels, not framebuffer resolution.
		vec2 uv = sceneUv - 0.5;
		float vignette = smoothstep(0.24, 0.77, length(uv * vec2(1.07, 0.94)));
		vec2 grid = (sceneUv * vec2(OrbitView.x, 1.0)) * OrbitView.y / 7.0;
		vec2 cell = fract(grid) - 0.5;
		float aa = clamp(fwidth(grid.y) * 0.5, 0.011, 0.16);
		float dotMask = 1.0 - smoothstep(0.135 - aa, 0.135 + aa, length(cell));
		float alpha = mix(0.52, 0.84, vignette);
		vec3 tint = mix(vec3(0.021, 0.113, 0.180), vec3(0.008, 0.022, 0.057), vignette);
		fragColor = vec4(mix(tint, vec3(1.0), dotMask * (0.0353 / alpha)), alpha);
		return;
	}
	if (!loading && OrbitView.z <= 0.0) {
		fragColor = vec4(displayColor(VOID), 1.0);
		return;
	}

	float aspect = OrbitView.x;
	float cycle = OrbitView.y * (TAU / 240.0);
	float narrow = 1.0 - smoothstep(0.72, 1.45, aspect);
	float wide = smoothstep(1.55, 2.55, aspect);
	float compact = loading ? narrow : max(narrow, OrbitView.w);
	vec2 center = loading
		? mix(vec2(0.65 - 0.03 * wide, 0.44), vec2(0.58, 0.34), compact)
		: mix(vec2(0.755 - 0.022 * wide, 0.46), vec2(0.64, 0.345), compact);
	float shadowSize = loading ? mix(0.191, 0.219, wide) : mix(0.149, 0.173, wide);
	shadowSize = mix(shadowSize, min(aspect * 0.234, 0.146), compact);
	float phase = loading ? 1.0 : OrbitIntro;
	float travel = smoothstep(0.32, 0.76, phase);
	float pull = smoothstep(0.02, 0.78, phase);
	center = mix(vec2(0.5, 0.46), center, travel);
	shadowSize = mix(min(0.48, aspect * 0.46), shadowSize, pull);
	vec2 ratio = vec2(aspect, -1.0);
	float pixel = max(fwidth(sceneUv.x) * aspect, fwidth(sceneUv.y));
	vec2 drift = vec2(0.009 * sin(cycle), 0.006 * (1.0 - cos(cycle)));
	float roll = mix(-0.052, loading ? 0.20 : 0.116, pull);
	vec2 p = rotate((sceneUv - center) * ratio + drift, roll);
	float tilt = mix(0.035, loading ? 0.204 : 0.148, pull) + 0.011 * sin(cycle);
	vec2 sky = (sceneUv - vec2(0.61, 0.27)) * ratio + 0.20 * drift;
	vec3 light = blackHole(p, rotate(sky, roll), shadowSize, pixel, tilt, cycle);

	// Compose the two shots around their different foreground controls, not an overlaid lens flare.
	float rail = loading
		? smoothstep(0.50, 0.83, sceneUv.y) * (1.0 - smoothstep(0.27, 0.76, sceneUv.x))
		: (1.0 - smoothstep(0.14, 0.59, sceneUv.x)) * mix(1.0, smoothstep(0.29, 0.54, sceneUv.y), compact);
	float footer = 1.0 - 0.65 * smoothstep(0.72, 0.99, sceneUv.y);
	float exposure = mix(1.0, 0.10, rail * travel) * footer;
	// Cool the interstellar dust without shifting the incandescent disk or the true black of its shadow.
	float skyWeight = smoothstep(1.4, 3.0, length(p) / shadowSize);
	vec3 backdrop = light * exposure * mix(vec3(1.0), vec3(0.55, 1.12, 2.1), skyWeight);
	if (!loading) {
		float titleShade = 1.0 - smoothstep(0.08, 0.22, abs(sceneUv.y - 0.46));
		backdrop *= 1.0 - 0.88 * titleShade * (1.0 - travel);
		backdrop += vec3(0.001, 0.005, 0.011) * rail * travel;
		backdrop = mix(VOID, backdrop, smoothstep(0.0, 0.42, OrbitView.z));
	}
	vec3 color = displayColor(backdrop);
	if (!loading) {
		color += orbitScale(p, shadowSize, pixel, phase) * smoothstep(0.38, 0.78, phase);
	}
	fragColor = vec4(color, loading ? OrbitView.z : 1.0);
}
