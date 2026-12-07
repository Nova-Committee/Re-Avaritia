#version 150

#moj_import <avaritia_black_hole.glsl>

in vec2 imagePosition;
flat in vec2 diskTiming;

out vec4 fragColor;

void main() {
    vec4 effect = avaritiaBlackHole(imagePosition, diskTiming);
    if (effect.a < 0.003) {
        discard;
    }
    fragColor = effect;
}
