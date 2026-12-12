#version 150

in vec3 Position;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
out vec3 skyRay;

void main() {
	gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
	skyRay = Position;
}
