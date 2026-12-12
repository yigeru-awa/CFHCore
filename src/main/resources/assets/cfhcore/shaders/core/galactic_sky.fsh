#version 150

uniform sampler2D GalacticSurvey;
// Inverse celestial X rotation (cos, -sin), weather-adjusted visibility, visible moon.
uniform vec4 SkyView;
in vec3 skyRay;
out vec4 fragColor;

void main() {
	vec3 ray = normalize(skyRay);
	vec3 local = vec3(ray.x, SkyView.x * ray.y - SkyView.y * ray.z, SkyView.y * ray.y + SkyView.x * ray.z);
	float air = smoothstep(0.015, 0.43, local.y);
	// The galactic core clears the horizon near vanilla midnight. These axes rotate with the sky.
	vec3 centre = normalize(vec3(0.74, -0.49, 0.46));
	vec3 across = normalize(cross(centre, vec3(-0.26, -0.64, 0.72)));
	vec3 pole = cross(across, centre);
	float latitude = asin(clamp(dot(ray, pole), -1.0, 1.0));
	float longitude = atan(dot(ray, across), dot(ray, centre));
	vec2 uv = vec2(0.5 - longitude * 0.15915494, 0.5 - latitude * 0.31830989);
	vec3 light = texture(GalacticSurvey, uv).rgb;
	// RGB is diffuse light; alpha locates individual survey stars without stretching their JPEG halos.
	ivec2 size = textureSize(GalacticSurvey, 0);
	vec2 texel = vec2(uv.x, clamp(uv.y, 0.0, 0.999999)) * vec2(size);
	ivec2 point = ivec2(mod(floor(texel.x), float(size.x)), floor(texel.y));
	float brightness = texelFetch(GalacticSurvey, point, 0).a;
	float antialias = clamp(length(fwidth(ray)) * 115.0, 0.04, 0.25);
	float radius = 0.13 + brightness * 0.07 + antialias;
	float star = brightness * (1.0 - smoothstep(0.06, radius, length(fract(texel) - 0.5)));
	vec3 stars = vec3(0.89, 0.94, 1.0) * star;
	// Avoid additive stars over the moon face. The native moon draw and phases are untouched.
	float lunar = 1.0 - SkyView.w * smoothstep(0.993, 0.997, -ray.y);
	float exposure = pow(SkyView.z, 1.45) * air * lunar;
	fragColor = vec4(light + stars, exposure);
}
