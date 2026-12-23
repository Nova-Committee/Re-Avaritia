package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelMath;

import static committee.nova.mods.avaritia.client.ModeWheelSurface.*;

/** Shader shared by the static asset tool and the resource reload workers. Colors are straight ARGB. */
class ModeWheelFrames {
    @FunctionalInterface
    interface Pixel { void set(int x, int y, int argb); }

    private static final int[] SILVER = {0xa1bcd6, 0xcbdff2, 0xf5faff, 0xe3f0fe, 0xcddff0, 0xb6cee5, 0xeaf6ff};
    private static final int[] VIOLET = {0xa596c9, 0xd4c9f2, 0xf5f0ff, 0xe5dcff, 0xd8cafa, 0xbca7ed, 0xf3edff};
    private static final double[] STOPS = {.36, .415, .56, .75, .86, .935, .98};
    static final int DARK = 0x0b1627;
    static final int SAMPLES = 3;
    final double step, halfAngle, inner;

    ModeWheelFrames(int count) {
        var layout = ModeWheelMath.layout(1000, 1000, count);
        step = ModeWheelMath.TWO_PI / count;
        halfAngle = step / 2 - layout.gapRadians();
        inner = layout.innerRadius() / layout.outerRadius();
    }

    void draw(Pixel atlas) {
        for (int cell = 2; cell < ARC; cell++) {
            int u = cell % 8 * HALF;
            int v = cell / 8 * HALF * 2 + HALF;
            double lift = (cell - 1.0) / STEPS;
            double sin = Math.sin(TILT * lift) / FOCAL_LENGTH;
            double cos = Math.cos(TILT * lift);
            for (int y = -HALF; y < HALF; y++) {
                for (int x = 0; x < HALF; x++) {
                    int a = 0, r = 0, g = 0, b = 0;
                    for (int j = 0; j < SAMPLES; j++) for (int i = 0; i < SAMPLES; i++) {
                        double dx = (x + (i + .5) / SAMPLES) / RADIUS;
                        double dy = (y + (j + .5) / SAMPLES) / RADIUS;
                        int color = raised(dx, dy, lift, sin, cos);
                        int alpha = color >>> 24;
                        a += alpha;
                        r += alpha * (color >> 16 & 255);
                        g += alpha * (color >> 8 & 255);
                        b += alpha * (color & 255);
                    }
                    if (a != 0) atlas.set(u + x, v + y, (a / (SAMPLES * SAMPLES) << 24) | r / a << 16 | g / a << 8 | b / a);
                }
            }
        }
    }

    // Invert the tangent-hinge perspective map once per sample. Keep a thin bevel behind the lifted face.
    private int raised(double x, double y, double lift, double sin, double cos) {
        double arm = (x - inner) / (cos + x * sin);
        double px = inner + arm, py = y * (1 - arm * sin);
        double radius = Math.sqrt(px * px + py * py);
        double a = Math.atan2(py, px);
        double side = radius * (halfAngle - Math.abs(a));
        if (x * x + y * y < inner * inner || side < -.014 || radius < inner - .012 || radius > 1.023) return 0;
        if (radius > 1 || side < 0 || radius < inner) {
            // Clip the shadow to this half of the seam, including room for the filter footprint.
            if (Math.abs(Math.atan2(y, x)) >= step * .5 - .018) return 0;
            double edge = Math.max(radius - 1, Math.max(-side, inner - radius));
            double shadow = Math.max(0, 1 - edge / .018) * lift;
            if (radius > 1 && side >= 0) return ((int) (145 * shadow) << 24) | 0xc7aaff;
            if (edge < .009 * lift) return 0xff615778;
            return (int) (170 * shadow) << 24 | DARK;
        }
        int color = metal(radius, a + step * .5, side, lift);
        if (radius >= .978 && radius < .992 && side > .005) color = 0xfffaff;
        return 0xff000000 | color;
    }

    static int metal(double r, double a, double side, double lift) {
        if (side < .008 || r >= .972 || r < .367) return mix(0x1e3247, 0x504268, lift);
        if (r > .963) return 0xffffff;
        int i = 1;
        while (r > STOPS[i]) i++;
        double t = (r - STOPS[i - 1]) / (STOPS[i] - STOPS[i - 1]);
        int color = mix(mix(SILVER[i - 1], SILVER[i], t), mix(VIOLET[i - 1], VIOLET[i], t), lift);
        if (r > .45 && r < .865) {
            double stars = a * 72 / ModeWheelMath.TWO_PI;
            int k = (int) Math.round(stars);
            double offset = (k * 137 + k * k * 19) % 379 / 1000.0;
            if (Math.abs(stars - k) < .063 && Math.abs(r - .466 - offset) < .005) {
                return k % 5 == 0 ? 0xa1bdd9 : 0xffffff;
            }
        }
        return color;
    }

    static int mix(int a, int b, double t) {
        int weight = (int) Math.round(Math.max(0, Math.min(1, t)) * 256);
        int rb = ((a & 0xff00ff) * (256 - weight) + (b & 0xff00ff) * weight) >>> 8 & 0xff00ff;
        int g = ((a & 0xff00) * (256 - weight) + (b & 0xff00) * weight) >>> 8 & 0xff00;
        return rb | g;
    }
}
