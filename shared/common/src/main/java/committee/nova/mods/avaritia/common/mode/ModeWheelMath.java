package committee.nova.mods.avaritia.common.mode;

/** Geometry helpers kept free of loader and client GUI types. */
public final class ModeWheelMath {
    public static final double START_ANGLE = -Math.PI / 2.0D;
    public static final double TWO_PI = Math.PI * 2.0D;

    /** Shared logical-space geometry for both HUD drawing and mouse hit testing. */
    public record Layout(double centerX, double centerY, double innerRadius, double outerRadius,
                         double nodeRadius, double gapRadians, double iconScale, double textScale,
                         double backdropRadius, double hubRadius) {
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
        // At 854x480 the 1x and 2x GUI settings should produce the same physical glyph size.
        double textScale = clamp(outerRadius / (240.0D * 0.27D), 1.0D, 2.0D);
        double iconScale = textScale * 0.68D;
        double hubRadius = innerRadius * 0.93D;
        double backdropRadius = outerRadius + Math.max(5.0D, outerRadius * 0.045D);
        return new Layout(centerX, centerY, innerRadius, outerRadius, nodeRadius, gapRadians,
                iconScale, textScale, backdropRadius, hubRadius);
    }

    public record Header(int badgeY, int halfHeight, int noticeTop, int noticeTextY, int noticeBottom) { }

    /** Reserve a separate line above the item panel, including room for the confirm pulse. */
    public static Header header(Layout layout) {
        double scale = layout.textScale();
        int half = (int) Math.ceil(10 * scale);
        int top = (int) Math.floor(layout.centerY() - layout.backdropRadius() - 4 * scale) - 2 * half;
        int noticeBottom = top - (int) Math.ceil(6 * scale);
        int noticeTop = noticeBottom - (int) Math.ceil(14 * scale);
        return new Header(top + half, half, noticeTop, noticeTop + (int) Math.round(2 * scale), noticeBottom);
    }

    public record Node(int iconX, int iconY, int checkX, int checkRadius,
                       int labelX, int labelY, int valueY, double labelWidth) { }

    /** Fit one or two text lines between the hub and rim. Hit testing still uses the full sector. */
    public static Node node(Layout layout, int count, int index, boolean group, boolean checked) {
        double scale = layout.textScale();
        double angle = sectorCenterAngle(index, count);
        int dx = (int) Math.round(Math.cos(angle) * layout.nodeRadius());
        int dy = (int) Math.round(Math.sin(angle) * layout.nodeRadius());
        int x = (int) layout.centerX() + dx;
        int y = (int) layout.centerY() + dy;
        int iconY = y - (int) Math.round((group ? 12 : 8) * scale);
        int checkRadius = (int) Math.round(5 * scale);
        int iconX = checked ? x - (int) Math.round(4 * scale) : x;
        int checkX = iconX + (int) Math.ceil(8 * layout.iconScale() * 1.03) + checkRadius + 1;
        int labelY = y + (int) Math.round((group ? -4 : 1) * scale);
        int valueY = y + (int) Math.round(6 * scale);
        double top = labelY - layout.centerY();
        double bottom = (group ? valueY : labelY) + Math.ceil(10 * scale) - layout.centerY();
        double near = Math.max(0, Math.max(top, -bottom));
        double far = Math.max(Math.abs(top), Math.abs(bottom));
        double inner = chord(layout.innerRadius() + scale, near);
        double outer = chord(layout.outerRadius() - scale, far);
        double preferred = layout.nodeRadius() * (count >= 6 ? 0.64 : 0.96);
        double half = Math.min(preferred / 2, dx == 0 ? outer : (outer - inner) / 2);
        double offset = dx == 0 ? 0 : Math.copySign(clamp(Math.abs(dx), inner + half, outer - half), dx);
        return new Node(iconX, iconY, checkX, checkRadius, (int) Math.round(layout.centerX() + offset),
                labelY, valueY, Math.max(1, 2 * half - 1));
    }

    public record Label(double anchorX, double scaleX, double scaleY) { }

    /** Fit this line's measured advance inside the painted face, independently of the hit radii. */
    public static Label label(Layout layout, Node node, boolean group, int y, int length) {
        double scale = fitTextScale(length, layout.textScale(), node.labelWidth());
        double top = y - layout.centerY() - scale;
        double bottom = y - layout.centerY() + 9 * scale;
        // ModeWheelAtlas.metal and arc: reserve the saved arc even on unselected choices so a
        // change of selection never moves the text. Group headings and values have no arc.
        double radius = layout.outerRadius();
        double padding = 1.25 * layout.textScale(); // Filtered edges and rounding to screen pixels.
        double inner = chord(radius * (group ? .367 : .388) + padding, Math.max(0, Math.max(top, -bottom)));
        double outer = chord(radius * .963 - padding, Math.max(Math.abs(top), Math.abs(bottom)));
        double cx = layout.centerX();
        double left = cx + (node.labelX() > cx ? inner : -outer);
        double right = cx + (node.labelX() < cx ? -inner : outer);

        // The font draws at integer -length / 2, so odd advances have unequal halves.
        // Move the anchor only as far as needed. Keep the original height on overlong lines.
        double widthScale = fitTextScale(length, scale, Math.max(1, right - left));
        int before = length / 2;
        double anchor = clamp(node.labelX(), left + before * widthScale, right - (length - before) * widthScale);
        return new Label(anchor, widthScale, scale);
    }

    private static double chord(double radius, double distance) {
        return Math.sqrt(Math.max(0, radius * radius - distance * distance));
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
