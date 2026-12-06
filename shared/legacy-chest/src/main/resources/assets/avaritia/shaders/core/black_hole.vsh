#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 imagePosition;
flat out vec4 diskColor;
flat out vec2 diskTiming;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    imagePosition = UV0 * 2.0 - 1.0;
    diskColor = Color;
    diskTiming = vec2(UV1) * vec2(1.0 / 128.0, 1.0 / 4096.0);
}
