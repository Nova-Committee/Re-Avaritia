package committee.nova.mods.avaritia.common.mode;

/** Geometry helpers kept free of loader and client GUI types. */
public final class ModeWheelMath {
    public static final double START_ANGLE = -Math.PI / 2.0D;
    public static final double TWO_PI = Math.PI * 2.0D;

    private ModeWheelMath() {
    }

    public static int sector(double mouseX, double mouseY, double centerX, double centerY, int count, double deadZone) {
        return sector(mouseX, mouseY, centerX, centerY, count, deadZone, Double.POSITIVE_INFINITY, 0.0D);
    }

    /**
     * Returns the radial sector under a point. The same inner/outer ring and angular gap are used by the HUD renderer.
     */
    public static int sector(double mouseX, double mouseY, double centerX, double centerY, int count,
                             double innerRadius, double outerRadius, double gapRadians) {
        if (count <= 0) return -1;
        double dx = mouseX - centerX;
        double dy = mouseY - centerY;
        double distanceSquared = dx * dx + dy * dy;
        if (distanceSquared < innerRadius * innerRadius || distanceSquared > outerRadius * outerRadius) return -1;
        double angle = Math.atan2(dy, dx) - START_ANGLE;
        angle %= TWO_PI;
        if (angle < 0.0D) angle += TWO_PI;
        double step = TWO_PI / count;
        int result = (int) Math.floor(angle / step);
        result = Math.min(count - 1, Math.max(0, result));
        double fromCenter = angle - (result + 0.5D) * step;
        double halfSector = Math.max(0.0D, step * 0.5D - Math.max(0.0D, gapRadians));
        return Math.abs(fromCenter) <= halfSector ? result : -1;
    }

    public static double sectorCenterAngle(int index, int count) {
        if (count <= 0) return START_ANGLE;
        return START_ANGLE + (index + 0.5D) * TWO_PI / count;
    }
}
