// Thin disk around a Schwarzschild black hole, in units G*M/c^2.
const float BH_PI = 3.14159265359;
const float BH_CRITICAL_IMPACT = 5.19615242;
const float BH_INNER_RADIUS = 6.0;
const float BH_OUTER_RADIUS = 16.5;

float bhGaussian(float value) {
    return exp(-value * value);
}

float bhNonzero(float value) {
    return value < 0.0 ? min(value, -0.00001) : max(value, 0.00001);
}

// u = M/r and d²u/dφ² = 3u² - u for a Schwarzschild null geodesic.
float bhOrbitAcceleration(float u) {
    return u * (3.0 * u - 1.0);
}

vec4 bhDiskEmission(float u, float phi, vec2 ray, vec3 axis, float age) {
    float radius = 1.0 / max(u, 0.0001);
    float opacity = smoothstep(BH_INNER_RADIUS, BH_INNER_RADIUS + 1.1, radius)
            * (1.0 - smoothstep(BH_OUTER_RADIUS - 3.5, BH_OUTER_RADIUS, radius));
    if (opacity <= 0.0) {
        return vec4(0.0);
    }

    vec3 point = vec3(ray * sin(phi), cos(phi));
    vec3 diskX = cross(axis, vec3(0.0, 0.0, 1.0));
    diskX = dot(diskX, diskX) < 0.0001 ? vec3(1.0, 0.0, 0.0) : normalize(diskX);
    vec3 diskY = cross(axis, diskX);
    float azimuth = atan(dot(point, diskY), bhNonzero(dot(point, diskX)));
    // Orbital angular speed varies as r^-3/2, stretching the texture into filaments.
    float flow = azimuth - age * 2.8 * inversesqrt(radius) / radius;
    float wisps = sin(17.0 * flow + radius * 5.1 + 0.7 * sin(4.0 * flow + radius));
    float lanes = sin(radius * 9.0 + 2.0 * sin(6.0 * flow) + 0.8 * wisps);
    float turbulence = 0.67 + 0.13 * wisps + 0.1 * lanes + 0.1 * sin(33.0 * flow - radius * 7.0);

    // Combine gravitational and transverse redshift with the orbital line-of-sight velocity.
    float velocity = sqrt(u / (1.0 - 2.0 * u));
    float shift = sqrt(1.0 - 3.0 * u) / (1.0 - velocity * cross(axis, point).z);
    float beaming = shift * shift * shift;
    float heat = clamp(6.0 * u * shift, 0.0, 1.0);
    vec3 emission = mix(vec3(1.0, 0.25, 0.045), vec3(1.0, 0.88, 0.60), heat * heat);
    emission = mix(emission, vec3(0.83, 0.91, 1.0), smoothstep(0.98, 1.25, shift) * 0.34);
    vec3 radiance = emission * (1.85 * turbulence * beaming * (0.39 + heat));
    return vec4(vec3(1.0) - exp(-radiance), opacity);
}

vec4 bhTraceDisk(float impact, vec2 ray, vec3 axis, float age) {
    // A small angular thickness lets an exactly edge-on disk retain a finite midplane image.
    float elevation = axis.z < 0.0 ? min(axis.z, -0.060) : max(axis.z, 0.060);
    float crossing = atan(-elevation, bhNonzero(dot(axis.xy, ray)));
    if (crossing < 0.0) {
        crossing += BH_PI;
    }

    const float stepAngle = 0.10;
    float u = 0.0;
    float velocity = 1.0 / impact;
    vec4 disk = vec4(0.0);
    for (int step = 1; step <= 64; ++step) {
        float phi = float(step) * stepAngle;
        float halfVelocity = velocity + 0.5 * stepAngle * bhOrbitAcceleration(u);
        float nextU = u + stepAngle * halfVelocity;
        if (phi >= crossing) {
            float diskU = mix(u, nextU, clamp((crossing - phi + stepAngle) / stepAngle, 0.0, 1.0));
            vec4 emission = bhDiskEmission(diskU, crossing, ray, axis, age);
            disk += vec4(emission.rgb * emission.a, emission.a) * (1.0 - disk.a);
            crossing += BH_PI;
            if (disk.a > 0.99 || crossing >= 2.0 * BH_PI) {
                break;
            }
        }
        if (nextU <= 0.0 || nextU > 0.45) {
            break;
        }
        velocity = halfVelocity + 0.5 * stepAngle * bhOrbitAcceleration(nextU);
        u = nextU;
    }
    return disk;
}

float bhShadowRadius(float absorption) {
    return mix(0.224, 0.253, absorption);
}

float bhVisibility(float evaporation) {
    return 1.0 - smoothstep(0.42, 1.0, evaporation);
}

vec4 avaritiaBlackHole(vec2 position, vec4 diskColor, vec2 timing) {
    float radius = length(position);
    float aa = clamp(fwidth(radius), 0.001, 0.040);
    float shadowRadius = bhShadowRadius(diskColor.a);
    float impact = radius * BH_CRITICAL_IMPACT / shadowRadius;
    float age = timing.x;
    float fade = bhVisibility(timing.y);
    if (radius >= 0.995 || fade <= 0.0) {
        return vec4(0.0);
    }

    vec3 axis = normalize(diskColor.rgb * 2.0 - 1.0);
    vec2 ray = position / max(radius, 0.0001);
    float rimDistance = radius - shadowRadius;
    float shadow = 1.0 - smoothstep(-aa, aa, rimDistance);
    vec4 disk = vec4(0.0);
    if (impact >= BH_CRITICAL_IMPACT && impact < BH_OUTER_RADIUS + 3.0) {
        disk = bhTraceDisk(impact, ray, axis, age);
    }

    // Unresolved higher-order images concentrate just outside the critical curve.
    float approaching = cross(axis, vec3(ray, 0.0)).z;
    float boost = mix(0.43, 1.0, smoothstep(-0.8, 0.8, approaching));
    float photon = bhGaussian((rimDistance - 0.009) / max(0.006, aa * 0.68));
    float scattered = bhGaussian((rimDistance - 0.023) / 0.026) * 0.23;
    float glow = clamp((photon * 0.93 + scattered) * boost, 0.0, 1.0);
    vec3 rim = mix(vec3(1.0, 0.52, 0.17), vec3(1.0, 0.95, 0.74), boost);
    vec3 light = disk.rgb + rim * glow * (1.0 - 0.52 * disk.a);
    float emissionAlpha = disk.a + glow * (1.0 - disk.a);
    vec3 premultiplied = clamp(light, vec3(0.0), vec3(emissionAlpha)) * (1.0 - shadow);
    float alpha = mix(emissionAlpha, 1.0, shadow);
    alpha *= fade * (1.0 - smoothstep(0.94, 0.995, radius));
    return vec4(premultiplied / max(mix(emissionAlpha, 1.0, shadow), 0.0001), alpha);
}
