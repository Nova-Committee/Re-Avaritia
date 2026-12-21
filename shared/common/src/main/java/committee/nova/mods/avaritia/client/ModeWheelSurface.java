package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelMath;

import java.util.ArrayList;
import java.util.List;

/** A single coverage layer for the disk and sectors, in framebuffer pixels relative to the hub. */
final class ModeWheelSurface {
    private static final int NORMAL = 0xF21B1031;
    private static final int ACTIVE = 0xF429787F;
    private static final int HOVER = 0xF7612BC2;
    private static final int HUB = 0xF5190D2E;
    private static final int GAP = 0xF20E081B;
    private static final int RIM = 0xF2513475;

    @FunctionalInterface
    interface Fill {
        void fill(int left, int top, int right, int bottom, int color);
    }

    private record Span(int left, int y, int right, int sector, int normal, int active, int hover) { }

    private final List<Span> spans = new ArrayList<>();
    private ModeWheelMath.Layout layout;
    private double scale;
    private int count;

    void draw(Fill fill, ModeWheelMath.Layout layout, double guiScale, boolean[] active, int selected, double opacity) {
        if (active.length == 0 || opacity <= 0) return;
        if (!layout.equals(this.layout) || scale != guiScale || count != active.length) {
            this.layout = layout;
            scale = guiScale;
            count = active.length;
            rasterize();
        }
        for (Span span : spans) {
            int color = span.normal;
            if (span.sector >= 0) {
                if (span.sector == selected) color = span.hover;
                else if (active[span.sector]) color = span.active;
            }
            int alpha = (int) Math.round((color >>> 24) * opacity);
            if (alpha > 0) fill.fill(span.left, span.y, span.right, span.y + 1, alpha << 24 | (color & 0xffffff));
        }
    }

    // Cache just the current shape. Moving the pointer and changing hands only choose span colors.
    private void rasterize() {
        spans.clear();
        double outer = layout.outerRadius() * scale;
        double inner = layout.innerRadius() * scale;
        double step = ModeWheelMath.TWO_PI / count;
        int extent = (int) Math.ceil(outer + 0.5);
        for (int y = -extent; y < extent; y++) {
            int start = -extent;
            int previous = 0;
            for (int x = -extent; x < extent; x++) {
                int pixel = coverage(x + 0.5, y + 0.5, inner, outer, step);
                if (pixel == previous) continue;
                append(start, y, x, previous);
                previous = pixel;
                start = x;
            }
            append(start, y, extent, previous);
        }
    }

    // Four bytes: outer coverage, rim blend, sector coverage, one-based sector (zero for hub/gaps).
    private int coverage(double x, double y, double inner, double outer, double step) {
        double radius = Math.sqrt(x * x + y * y);
        double inset = outer - radius;
        if (inset <= -0.5) return 0;
        double fromHub = radius - inner;
        if (fromHub < 0) return 0xff000000 | fraction(1.4 + fromHub) << 16;
        int edge = fraction(inset + 0.5) << 24 | fraction(Math.max(1.5 - inset, 1.0 - fromHub)) << 16;
        if (inset <= 0) return edge;
        double angle = Math.atan2(y, x) - ModeWheelMath.START_ANGLE;
        if (angle < 0) angle += ModeWheelMath.TWO_PI;
        int sector = Math.min(count - 1, (int) (angle / step));
        double side = step * 0.5 - Math.abs(angle - (sector + 0.5) * step) - layout.gapRadians();
        // Fade inward from the exact hit boundaries. A gap never receives a neighbor's hover color.
        int weight = fraction(Math.min(Math.min(inset, fromHub), radius * Math.sin(side)));
        return edge | weight << 8 | (sector + 1);
    }

    private void append(int left, int y, int right, int mask) {
        if (mask == 0) return;
        int sector = (mask & 255) - 1;
        int rim = mask >>> 16 & 255;
        int amount = mask >>> 8 & 255;
        int base = blend(sector < 0 && mask >>> 24 == 255 ? HUB : GAP, RIM, rim);
        if ((mask >>> 24) < 255) base = ((base >>> 24) * (mask >>> 24) / 255) << 24 | (base & 0xffffff);
        spans.add(new Span(left, y, right, sector, blend(base, NORMAL, amount),
                blend(base, ACTIVE, amount), blend(base, HOVER, amount)));
    }

    private static int fraction(double value) {
        return (int) Math.round(255 * Math.max(0, Math.min(1, value)));
    }

    private static int blend(int from, int to, int amount) {
        if (amount == 0) return from;
        if (amount == 255) return to;
        int color = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = from >>> shift & 255;
            int b = to >>> shift & 255;
            color |= ((a * (255 - amount) + b * amount + 127) / 255) << shift;
        }
        return color;
    }
}
