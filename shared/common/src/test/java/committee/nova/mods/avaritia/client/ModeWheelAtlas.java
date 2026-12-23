package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelMath;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static committee.nova.mods.avaritia.client.ModeWheelSurface.*;

/** Rebuild the two static layers from the repository root. Dynamic sectors never enter the pack. */
public final class ModeWheelAtlas extends ModeWheelFrames {
    private static final int[] RAINBOW = {0xf97efa, 0xff7b85, 0xffec7e, 0x78ff9b, 0x71e9ff, 0x9a89ff, 0xf97efa};
    private final double hub;

    private ModeWheelAtlas(int count) {
        super(count);
        var layout = ModeWheelMath.layout(1000, 1000, count);
        hub = layout.hubRadius() / layout.outerRadius();
    }

    public static void main(String[] args) throws IOException {
        Path folder = Path.of(args.length == 0 ? "shared/common/src/main/resources/assets/avaritia/textures/gui" : args[0]);
        Files.createDirectories(folder);
        for (int n : new int[]{2, 3, 4, 6}) {
            Path file = folder.resolve("mode_wheel_" + n + ".png");
            var wheel = new ModeWheelAtlas(n);
            ImageIO.write(wheel.bake(false), "png", file.toFile());
            ImageIO.write(wheel.bake(true), "png", folder.resolve("mode_wheel_" + n + "_arc.png").toFile());
            Files.writeString(file.resolveSibling(file.getFileName() + ".mcmeta"),
                    "{\n  \"texture\": {\n    \"blur\": true,\n    \"clamp\": true\n  }\n}\n");
        }
    }

    private BufferedImage bake(boolean mark) {
        int left = mark ? 0 : -HALF, right = mark ? HALF / 2 : HALF;
        int halfHeight = mark ? HALF / 2 : HALF;
        BufferedImage image = new BufferedImage(right - left, halfHeight * 2, BufferedImage.TYPE_INT_ARGB);
        for (int y = -halfHeight; y < halfHeight; y++) {
            for (int x = left; x < right; x++) {
                int a = 0, r = 0, g = 0, b = 0;
                for (int j = 0; j < SAMPLES; j++) for (int i = 0; i < SAMPLES; i++) {
                    double dx = (x + (i + .5) / SAMPLES) / RADIUS;
                    double dy = (y + (j + .5) / SAMPLES) / RADIUS;
                    int color = mark ? arc(dx, dy) : disk(dx, dy);
                    int alpha = color >>> 24;
                    a += alpha;
                    r += alpha * (color >> 16 & 255);
                    g += alpha * (color >> 8 & 255);
                    b += alpha * (color & 255);
                }
                if (a != 0) image.setRGB(x - left, y + halfHeight, (a / (SAMPLES * SAMPLES) << 24) | r / a << 16 | g / a << 8 | b / a);
            }
        }
        return image;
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

    private static double square(double v) { return v * v; }
}
