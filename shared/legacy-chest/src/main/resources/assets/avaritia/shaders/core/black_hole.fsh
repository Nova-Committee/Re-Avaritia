#version 150

#moj_import <avaritia_black_hole_disk.glsl>

in vec2 imagePosition;
flat in vec4 diskColor;
flat in vec2 diskTiming;

out vec4 fragColor;

void main() {
    vec4 effect = avaritiaBlackHole(imagePosition, diskColor, diskTiming);
    if (effect.a < 0.003) {
        discard;
    }
    fragColor = effect;
}
