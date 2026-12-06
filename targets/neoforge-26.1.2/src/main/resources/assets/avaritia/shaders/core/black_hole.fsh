#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:avaritia_black_hole_disk.glsl>

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 imagePosition;
flat in vec4 diskColor;
flat in vec2 diskTiming;

out vec4 fragColor;

void main() {
    vec4 effect = avaritiaBlackHole(imagePosition, diskColor, diskTiming);
    if (effect.a < 0.003) {
        discard;
    }
    fragColor = apply_fog(effect, sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
