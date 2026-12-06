#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:avaritia_black_hole_disk.glsl>

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec2 imagePosition;
layout(location = 3) flat in vec4 diskColor;
layout(location = 4) flat in vec2 diskTiming;

layout(location = 0) out vec4 fragColor;

void main() {
    // The earlier opaque draw blocks clouds behind the shadow. The blended disk draw
    // handles the antialiased limb and the evaporation fade at the same world depth.
    float radius = length(imagePosition);
    float aa = clamp(fwidth(radius), 0.001, 0.040);
    if (radius >= bhShadowRadius(diskColor.a) - aa || bhVisibility(diskTiming.y) < 0.999) {
        discard;
    }
    fragColor = apply_fog(vec4(0.0, 0.0, 0.0, 1.0), sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
