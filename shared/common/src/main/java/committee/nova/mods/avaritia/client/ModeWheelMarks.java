package committee.nova.mods.avaritia.client;

/** Center controls and saved-state marks do not depend on a font pack containing these glyphs. */
final class ModeWheelMarks {
    private ModeWheelMarks() { }

    @FunctionalInterface
    interface Fill {
        void fill(int left, int top, int right, int bottom, int color);
    }

    static void center(Fill fill, int x, int y, double radius, boolean back, int color) {
        int size = Math.max(5, (int) Math.round(radius * 0.38));
        int stroke = Math.max(2, size / 4);
        if (back) {
            int tip = y - size / 4;
            int arm = size * 2 / 3;
            line(fill, x - size, tip, x - size + arm, tip - arm, stroke, color);
            line(fill, x - size, tip, x - size + arm, tip + arm, stroke, color);
            line(fill, x - size, tip, x + size / 2, tip, stroke, color);
            line(fill, x + size / 2, tip, x + size, tip + size / 2, stroke, color);
            line(fill, x + size, tip + size / 2, x + size / 2, tip + size, stroke, color);
            line(fill, x + size / 2, tip + size, x, tip + size, stroke, color);
        } else {
            int s = size * 3 / 4;
            line(fill, x - s, y - s, x + s, y + s, stroke, color);
            line(fill, x - s, y + s, x + s, y - s, stroke, color);
        }
    }

    static void check(Fill fill, int x, int y, int r, int background, int color) {
        for (int row = -r; row < r; row++) {
            int half = (int) Math.round(Math.sqrt(r * r - (row + 0.5) * (row + 0.5)));
            fill.fill(x - half, y + row, x + half, y + row + 1, background);
        }
        int stroke = Math.max(1, (int) Math.round(r * 0.32));
        int arm = (int) Math.round(r * 0.55);
        line(fill, x - arm, y, x - 1, y + arm - 1, stroke, color);
        line(fill, x - 1, y + arm - 1, x + arm, y - arm + 1, stroke, color);
    }

    private static void line(Fill fill, int x, int y, int endX, int endY, int stroke, int color) {
        int steps = Math.max(Math.abs(endX - x), Math.abs(endY - y));
        for (int i = 0; i <= steps; i++) {
            int left = x + (int) Math.round((endX - x) * (double) i / steps) - stroke / 2;
            int top = y + (int) Math.round((endY - y) * (double) i / steps) - stroke / 2;
            fill.fill(left, top, left + stroke, top + stroke, color);
        }
    }
}
