package committee.nova.mods.avaritia.client.render.entity;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class BlackHoleVisual {
    static final int FULL_BRIGHT = 0x00F000F0;

    private BlackHoleVisual() {
    }

    static float size(float age, float evaporation) {
        float growth = Math.min(age / 14.0F, 1.0F);
        float collapse = 1.0F - 0.88F * evaporation * evaporation;
        return (0.19F + 1.44F * growth) * collapse;
    }

    static AABB bounds(Vec3 center, double size) {
        double diameter = size * 2.0 + 1.0;
        return AABB.ofSize(center, diameter, diameter, diameter);
    }

    static int timing(float age, float evaporation) {
        int time = Math.round(Math.min(age, 255.0F) * 128.0F);
        return time | Math.round(evaporation * 4096.0F) << 16;
    }
}
