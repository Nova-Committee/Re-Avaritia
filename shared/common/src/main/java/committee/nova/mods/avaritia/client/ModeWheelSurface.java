package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelMath;

/** Render-only state for one page. All slices in an atlas point right, with their hinge on the inner rim. */
final class ModeWheelSurface {
    static final int HALF = 192;
    static final int RADIUS = 174;
    static final int WIDTH = 8 * HALF;
    static final int HEIGHT = 4 * HALF;
    static final int STEPS = 12;
    static final int ARC = 2 + STEPS;
    static final double TILT = Math.toRadians(7.5);
    static final double FOCAL_LENGTH = 410.0 / 224.0;
    private static final long RAISE = 105_000_000L;
    private static final long LOWER = 95_000_000L;

    @FunctionalInterface
    interface Blit {
        void draw(float angle, int x, int y, int u, int v, int width, int height);
    }

    private final double[] from;
    private final long[] start;
    private final double[] lift;
    private int aim = -1;

    ModeWheelSurface(int count) {
        from = new double[count];
        start = new long[count];
        lift = new double[count];
    }

    // Evaluate the old curve first, including on reversal between two frames. No tick or input state is advanced.
    void advance(int next, long now) {
        for (int i = 0; i < lift.length; i++) {
            boolean raising = i == aim;
            double end = raising ? 1 : 0;
            if (lift[i] != end && now - start[i] > 0) {
                double elapsed = (double) (now - start[i]) / (raising ? RAISE : LOWER);
                double left = 1 - Math.min(1, elapsed);
                lift[i] = end + (from[i] - end) * left * left * left;
            }
            if (raising != (i == next)) {
                from[i] = lift[i];
                start[i] = now;
            }
        }
        aim = next;
    }

    double lift(int i) { return lift[i]; }

    /** Perspective projection along the sector bisector, in units of outer radius. Content stays upright. */
    double offset(ModeWheelMath.Layout layout, int index) {
        double angle = TILT * lift[index];
        double hinge = layout.innerRadius() / layout.outerRadius();
        double node = layout.nodeRadius() / layout.outerRadius();
        double arm = node - hinge;
        double projected = (hinge + arm * Math.cos(angle)) / (1 - arm * Math.sin(angle) / FOCAL_LENGTH);
        return (projected - node) * layout.outerRadius();
    }

    void draw(Blit blit, boolean[] active) {
        blit.draw(0, -HALF, -HALF, 0, 0, HALF * 2, HALF * 2);
        for (int i = 0; i < lift.length; i++) if (i != aim) face(blit, i);
        if (aim >= 0) face(blit, aim);
        // Draw the saved state last, even when the cursor points at that same sector.
        for (int i = 0; i < active.length; i++) if (active[i]) slice(blit, i, ARC);
    }

    private void face(Blit blit, int i) {
        int frame = (int) Math.round(lift[i] * STEPS);
        if (frame > 0) slice(blit, i, 1 + frame);
    }

    private void slice(Blit blit, int index, int cell) {
        float angle = (float) ModeWheelMath.sectorCenterAngle(index, lift.length);
        int halfHeight = cell == ARC ? HALF / 2 : HALF;
        int width = cell == ARC ? HALF / 2 : HALF;
        blit.draw(angle, 0, -halfHeight, cell % 8 * HALF, cell / 8 * HALF * 2 + HALF - halfHeight,
                width, halfHeight * 2);
    }
}
