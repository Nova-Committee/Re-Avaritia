#version 150

#moj_import <avaritia_black_hole.glsl>

in vec2 imagePosition;
flat in vec2 diskTiming;

out vec4 fragColor;

void main() {
    if (!bhOpaque(imagePosition)) {
        discard;
    }
    fragColor = vec4(0.0, 0.0, 0.0, 1.0);
}
