package committee.nova.mods.avaritia.client.render.entity;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class BlackHoleVisual {
    static final int FULL_BRIGHT = 0x00F000F0;

    private BlackHoleVisual() {
    }

    static float size(float age, float evaporation) {
        float growth = Math.max(0.0F, Math.min(age / 14.0F, 1.0F));
        growth = growth * growth * (3.0F - 2.0F * growth);
        float collapse = evaporation * evaporation * (3.0F - 2.0F * evaporation);
        return (0.05F + 1.58F * growth) * (1.0F - 0.94F * collapse);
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
