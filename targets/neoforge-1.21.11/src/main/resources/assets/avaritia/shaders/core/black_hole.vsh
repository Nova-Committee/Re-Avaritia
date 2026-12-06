#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec2 imagePosition;
flat out vec4 diskColor;
flat out vec2 diskTiming;

void main() {
    vec3 pos = Position + ModelOffset;
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    sphericalVertexDistance = fog_spherical_distance(pos);
    cylindricalVertexDistance = fog_cylindrical_distance(pos);
    imagePosition = UV0 * 2.0 - 1.0;
    diskColor = Color;
    diskTiming = vec2(UV1) * vec2(1.0 / 128.0, 1.0 / 4096.0);
}
