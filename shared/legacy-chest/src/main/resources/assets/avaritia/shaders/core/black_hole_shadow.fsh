#version 150

#moj_import <avaritia_black_hole_disk.glsl>

in vec2 imagePosition;
flat in vec4 diskColor;
flat in vec2 diskTiming;

out vec4 fragColor;

void main() {
    // The earlier opaque draw blocks clouds behind the shadow. The blended disk draw
    // handles the antialiased limb and the evaporation fade at the same world depth.
    float radius = length(imagePosition);
    float aa = clamp(fwidth(radius), 0.001, 0.040);
    if (radius >= bhShadowRadius(diskColor.a) - aa || bhVisibility(diskTiming.y) < 0.999) {
        discard;
    }
    fragColor = vec4(0.0, 0.0, 0.0, 1.0);
}
