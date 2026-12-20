package committee.nova.mods.avaritia.common.mode;

/** Geometry helpers kept free of loader and client GUI types. */
public final class ModeWheelMath {
    private ModeWheelMath() {
    }

    public static int sector(double mouseX, double mouseY, double centerX, double centerY, int count, double deadZone) {
        if (count <= 0) return -1;
        double dx = mouseX - centerX;
        double dy = mouseY - centerY;
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance < deadZone) return -1;
        double angle = Math.atan2(dy, dx) + Math.PI / 2.0D;
        if (angle < 0.0D) angle += Math.PI * 2.0D;
        int result = (int) Math.floor(angle / (Math.PI * 2.0D / count));
        return Math.min(count - 1, Math.max(0, result));
    }
}
