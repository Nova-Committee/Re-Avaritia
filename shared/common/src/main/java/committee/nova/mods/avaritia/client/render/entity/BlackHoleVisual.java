package committee.nova.mods.avaritia.client.render.entity;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/** The per-entity vertex attributes consumed by the black hole shaders. */
final class BlackHoleVisual {
    static final float BILLBOARD_SCALE = 1.35F;
    static final int FULL_BRIGHT = 0x00F000F0;

    private BlackHoleVisual() {
    }

    static double displayHeight(double billboardSize) {
        // A pearl can place the entity inside its impact block. Lift the optical center
        // so the shadow and lensed arcs rise above the surface as the effect grows.
        return 1.0 + billboardSize * 0.43;
    }

    static AABB bounds(Vec3 origin, double billboardSize) {
        double diameter = billboardSize * 2.0 + 1.0;
        Vec3 center = origin.add(0.0, displayHeight(billboardSize), 0.0);
        return AABB.ofSize(center, diameter, diameter, diameter);
    }

    static int diskColor(Quaternionfc cameraOrientation, float absorption) {
        // Fixed in world space so an observer sees the same inclined disk from any side.
        Vector3f diskNormal = new Vector3f(-0.12F, 1.0F, 0.20F).normalize();
        new Quaternionf(cameraOrientation).conjugate().transform(diskNormal);
        return encodeNormal(diskNormal.x) << 24 | encodeNormal(diskNormal.y) << 16
                | encodeNormal(diskNormal.z) << 8 | Math.round(unit(absorption) * 255.0F);
    }

    static int diskTiming(float age, float evaporation) {
        // Packed overlay shorts are read as data, never used to sample the overlay texture.
        int time = Math.round(Math.max(0.0F, Math.min(255.0F, age)) * 128.0F);
        return time | Math.round(unit(evaporation) * 4096.0F) << 16;
    }

    static float lifetimeProgress(float age, int lifetime) {
        return unit(age / lifetime);
    }

    static float lateFade(float age, int lifetime) {
        return unit((age - (lifetime - 14)) / 14.0F);
    }

    private static int encodeNormal(float component) {
        return Math.round(unit(component * 0.5F + 0.5F) * 255.0F);
    }

    private static float unit(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
