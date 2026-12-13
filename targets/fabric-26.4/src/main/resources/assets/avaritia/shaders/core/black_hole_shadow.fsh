#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:avaritia_black_hole.glsl>

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec2 imagePosition;
layout(location = 3) flat in vec2 diskTiming;

layout(location = 0) out vec4 fragColor;

void main() {
    if (!bhOpaque(imagePosition)) {
        discard;
    }
    fragColor = apply_fog(vec4(0.0, 0.0, 0.0, 1.0), sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
