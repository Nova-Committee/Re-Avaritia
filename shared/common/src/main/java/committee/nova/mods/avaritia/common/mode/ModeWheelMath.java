package committee.nova.mods.avaritia.common.mode;

/** Geometry helpers kept free of loader and client GUI types. */
public final class ModeWheelMath {
    public static final double START_ANGLE = -Math.PI / 2.0D;
    public static final double TWO_PI = Math.PI * 2.0D;

    /** Shared logical-space geometry for both HUD drawing and mouse hit testing. */
    public record Layout(double centerX, double centerY, double innerRadius, double outerRadius,
                         double nodeRadius, double gapRadians, double iconScale, double textScale,
                         double backdropRadius, double hubRadius, double hubInnerRadius, int cellSize) {
    }

    private ModeWheelMath() {
    }

    /**
     * Computes a compact wheel from the current logical HUD dimensions. The crowding factor keeps
     * larger mode lists readable while preserving the same geometry for rendering and hit testing.
     */
    public static Layout layout(int width, int height, int count) {
        double centerX = Math.max(0, width) / 2;
        double centerY = Math.max(0, height) / 2;
        double shortestSide = Math.max(1.0D, Math.min(width, height));
        double crowding = count <= 8 ? 1.0D : Math.max(0.70D, Math.sqrt(8.0D / count));
        double outerRadius = shortestSide * 0.27D * crowding;
        double innerRadius = outerRadius * 0.36D;
        double nodeRadius = (innerRadius + outerRadius) * 0.5D;
        double step = count > 0 ? TWO_PI / count : TWO_PI;
        double gapRadians = count > 0 ? Math.min(0.040D, step * 0.035D) : 0.0D;
        double scale = outerRadius / 130.0D;
        double iconScale = clamp(scale, 0.55D, 1.15D);
        double textScale = clamp(scale, 0.65D, 1.0D);
        double hubRadius = innerRadius * 0.93D;
        double hubInnerRadius = hubRadius * 0.82D;
        double backdropRadius = outerRadius + Math.max(5.0D, outerRadius * 0.045D);
        // Keep the radial perimeter at logical-pixel resolution on normal HUD sizes. The one-pixel
        // sampling removes the visible stair-step without changing hit geometry or the sector gap.
        int cellSize = outerRadius < 180.0D ? 1 : 2;
        return new Layout(centerX, centerY, innerRadius, outerRadius, nodeRadius, gapRadians,
                iconScale, textScale, backdropRadius, hubRadius, hubInnerRadius, cellSize);
    }

    /** A minimum font scale must never force a label outside its available width. */
    public static double fitTextScale(double textWidth, double scale, double maxWidth) {
        return Math.min(scale, maxWidth / Math.max(1.0D, textWidth));
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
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
