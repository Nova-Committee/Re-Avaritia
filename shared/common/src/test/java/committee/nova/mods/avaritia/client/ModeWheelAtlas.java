package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelMath;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static committee.nova.mods.avaritia.client.ModeWheelSurface.*;

/** Offline source for the four shipped textures. Run main from the repository root, never from the HUD. */
public final class ModeWheelAtlas {
    private static final int[] SILVER = {0xa1bcd6, 0xcbdff2, 0xf5faff, 0xe3f0fe, 0xcddff0, 0xb6cee5, 0xeaf6ff};
    private static final int[] VIOLET = {0xa596c9, 0xd4c9f2, 0xf5f0ff, 0xe5dcff, 0xd8cafa, 0xbca7ed, 0xf3edff};
    private static final double[] STOPS = {.36, .415, .56, .75, .86, .935, .98};
    private static final int[] RAINBOW = {0xf97efa, 0xff7b85, 0xffec7e, 0x78ff9b, 0x71e9ff, 0x9a89ff, 0xf97efa};
    private static final int DARK = 0x0b1627;
    private static final int SAMPLES = 3;
    private final double step, halfAngle, inner, hub;

    private ModeWheelAtlas(int count) {
        var layout = ModeWheelMath.layout(1000, 1000, count);
        step = ModeWheelMath.TWO_PI / count;
        halfAngle = step / 2 - layout.gapRadians();
        inner = layout.innerRadius() / layout.outerRadius();
        hub = layout.hubRadius() / layout.outerRadius();
    }

    public static void main(String[] args) throws IOException {
        Path folder = Path.of(args.length == 0 ? "shared/common/src/main/resources/assets/avaritia/textures/gui" : args[0]);
        Files.createDirectories(folder);
        for (int n : new int[]{2, 3, 4, 6}) {
            Path file = folder.resolve("mode_wheel_" + n + ".png");
            ImageIO.write(new ModeWheelAtlas(n).bake(), "png", file.toFile());
            Files.writeString(file.resolveSibling(file.getFileName() + ".mcmeta"),
                    "{\n  \"texture\": {\n    \"blur\": true,\n    \"clamp\": true\n  }\n}\n");
        }
    }

    private BufferedImage bake() {
        BufferedImage atlas = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        for (int cell = 0; cell <= ARC; cell++) {
            if (cell == 1) continue; // The stationary disk occupies the first two cells.
            int left = cell == 0 ? -HALF : 0;
            int u = cell % 8 * HALF - left;
            int v = cell / 8 * HALF * 2 + HALF;
            double lift = Math.max(0, (cell - 1.0) / STEPS);
            double sin = Math.sin(TILT * lift) / FOCAL_LENGTH;
            double cos = Math.cos(TILT * lift);
            for (int y = -HALF; y < HALF; y++) {
                for (int x = left; x < HALF; x++) {
                    int a = 0, r = 0, g = 0, b = 0;
                    for (int j = 0; j < SAMPLES; j++) for (int i = 0; i < SAMPLES; i++) {
                        double dx = (x + (i + .5) / SAMPLES) / RADIUS;
                        double dy = (y + (j + .5) / SAMPLES) / RADIUS;
                        int color = cell == 0 ? disk(dx, dy) : cell == ARC ? arc(dx, dy) : raised(dx, dy, lift, sin, cos);
                        int alpha = color >>> 24;
                        a += alpha;
                        r += alpha * (color >> 16 & 255);
                        g += alpha * (color >> 8 & 255);
                        b += alpha * (color & 255);
                    }
                    if (a != 0) atlas.setRGB(u + x, v + y, (a / (SAMPLES * SAMPLES) << 24) | r / a << 16 | g / a << 8 | b / a);
                }
            }
        }
        return atlas;
    }

    private int disk(double x, double y) {
        double radius = Math.sqrt(x * x + y * y);
        if (radius > 1) return 0;
        if (radius < hub) {
            if (radius > hub - .007) return 0xff000000 | mix(0xffffff, 0x819cb9, .5 + y);
            double light = Math.sqrt(square(x + .14 * hub) + square(y + .54 * hub)) / (1.6 * hub);
            return 0xff000000 | mix(0xf9fcff, 0xc4dbee, light * light);
        }
        double a = Math.atan2(y, x) - ModeWheelMath.START_ANGLE;
        if (a < 0) a += ModeWheelMath.TWO_PI;
        double side = radius * (halfAngle - Math.abs(a % step - step / 2));
        if (radius < inner || side <= 0) return 0xff000000 | DARK;
        int color = metal(radius, a, side, 0);
        if (radius >= .978 && radius < .992 && side > .005) {
            double hue = a * 6 / ModeWheelMath.TWO_PI;
            int i = Math.min(5, (int) hue);
            color = mix(RAINBOW[i], RAINBOW[i + 1], hue - i);
        }
        return 0xff000000 | color;
    }

    private int arc(double x, double y) {
        double radius = Math.sqrt(x * x + y * y);
        return radius >= inner && radius < inner + .028 && Math.abs(Math.atan2(y, x)) < halfAngle - .064
                ? 0xff00b9b6 : 0;
    }

    // Invert the tangent-hinge perspective map once per offline sample. Keep a thin bevel behind the lifted face.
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

    private static int metal(double r, double a, double side, double lift) {
        if (side < .008 || r >= .972 || r < .367) return mix(0x1e3247, 0x504268, lift);
        if (r > .963) return 0xffffff;
        int i = 1;
        while (r > STOPS[i]) i++;
        double t = (r - STOPS[i - 1]) / (STOPS[i] - STOPS[i - 1]);
        int color = mix(mix(SILVER[i - 1], SILVER[i], t), mix(VIOLET[i - 1], VIOLET[i], t), lift);
        double ticks = a * 120 / ModeWheelMath.TWO_PI;
        int tick = (int) Math.round(ticks);
        boolean major = tick % 5 == 0;
        if (side > .013 && r > (major ? .907 : .932) && Math.abs(ticks - tick) < (major ? .10 : .062)) {
            return mix(color, 0x304865, major ? .92 : .66);
        }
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

    private static double square(double v) { return v * v; }

    private static int mix(int a, int b, double t) {
        int weight = (int) Math.round(Math.max(0, Math.min(1, t)) * 256);
        int rb = ((a & 0xff00ff) * (256 - weight) + (b & 0xff00ff) * weight) >>> 8 & 0xff00ff;
        int g = ((a & 0xff00) * (256 - weight) + (b & 0xff00) * weight) >>> 8 & 0xff00;
        return rb | g;
    }
}
