#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:avaritia_black_hole.glsl>

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 imagePosition;
flat in vec2 diskTiming;

out vec4 fragColor;

void main() {
    if (!bhOpaque(imagePosition)) {
        discard;
    }
    fragColor = apply_fog(vec4(0.0, 0.0, 0.0, 1.0), sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
