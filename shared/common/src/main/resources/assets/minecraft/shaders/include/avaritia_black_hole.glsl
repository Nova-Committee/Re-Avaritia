// The same pixel grid defines the opaque silhouette and the emissive rim.
float bhPixelRadius(vec2 position) {
    const float pixels = 24.0;
    vec2 pixel = (floor(position * pixels) + vec2(0.5)) / pixels;
    return length(pixel);
}

bool bhOpaque(vec2 position) {
    return bhPixelRadius(position) < 0.72;
}

vec4 avaritiaBlackHole(vec2 position, vec2 timing) {
    float radius = bhPixelRadius(position);
    float phase = timing.y;
    float flash = smoothstep(0.42, 0.90, phase);
    if (radius < 0.74) {
        return vec4(vec3(0.05, 0.019, 0.09) * flash + vec3(0.94, 0.90, 0.99) * flash * flash, 1.0);
    }

    float pixels = floor(position.x * 24.0) + 2.0 * floor(position.y * 24.0);
    float twinkle = step(0.0, sin(pixels * 1.63 + floor(timing.x * 0.15) * 0.86));
    float shade = clamp(0.55 + 0.38 * (position.y - position.x * 0.35), 0.36, 0.95);
    vec3 dimViolet = mix(vec3(0.14, 0.058, 0.23), vec3(0.32, 0.18, 0.47), shade);
    vec3 edge = mix(dimViolet, vec3(0.95, 0.90, 1.0), flash);
    if (radius < 0.81) {
        return vec4(edge, 0.83 + flash * 0.17);
    }
    if (radius < 0.86 && twinkle > 0.0) {
        return vec4(edge, 0.25 + 0.55 * flash);
    }
    return vec4(0.0);
}
