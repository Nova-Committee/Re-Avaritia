package committee.nova.mods.avaritia.common.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Short trails converge on the core only while the server reports actual pull activity. */
final class BlackHoleEffects {
    private BlackHoleEffects() {
    }

    static void tickClient(GapingVoidEntity hole) {
        int activity = hole.activity();
        int evaporation = hole.evaporationTick();
        Vec3 center = hole.suctionCenter();
        if (evaporation >= 0) {
            evaporation(hole, center);
        } else if (activity > 0) {
            int count = 2 + activity / 3;
            double age = hole.tickCount;
            for (int i = 0; i < count; i++) {
                double angle = age * (0.16 + activity * 0.009) + i * 2.399963;
                double radius = 1.10 + hole.level().getRandom().nextDouble() * 1.25;
                double x = Math.cos(angle) * radius;
                double z = Math.sin(angle) * radius;
                double y = x * 0.21 - z * 0.10 + (hole.level().getRandom().nextDouble() - 0.5) * 0.32;
                hole.level().addParticle(ParticleTypes.REVERSE_PORTAL, center.x + x, center.y + y, center.z + z,
                        -x * 0.18 - z * 0.10, -y * 0.20, -z * 0.18 + x * 0.10);
                if (i == 0) {
                    hole.level().addParticle(ParticleTypes.WITCH, center.x + x * 0.8, center.y + y * 0.8, center.z + z * 0.8,
                            -x * 0.08, 0.0, -z * 0.08);
                }
            }
        }
    }

    private static void evaporation(GapingVoidEntity hole, Vec3 center) {
        float phase = hole.evaporationProgress(0.0F);
        int count = phase > 0.72F ? 12 : 4;
        double spread = 0.05 + phase * 0.29;
        for (int i = 0; i < count; i++) {
            double angle = hole.level().getRandom().nextDouble() * Math.PI * 2.0;
            double y = hole.level().getRandom().nextDouble() * 2.0 - 1.0;
            double horizontal = Math.sqrt(1.0 - y * y);
            Vec3 direction = new Vec3(horizontal * Math.cos(angle), y, horizontal * Math.sin(angle));
            Vec3 point = center.add(direction.scale(0.96 * (1.0 - phase)));
            Vec3 velocity = direction.scale(spread * (0.65 + hole.level().getRandom().nextDouble()));
            hole.level().addParticle(i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.CRIT,
                    point.x, point.y, point.z, velocity.x, velocity.y, velocity.z);
        }
    }

    static void evaporationSound(ServerLevel level, GapingVoidEntity hole, boolean finalPulse) {
        Vec3 center = hole.suctionCenter();
        level.playSound(null, center.x, center.y, center.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE,
                finalPulse ? 1.15F : 0.65F, finalPulse ? 1.7F : 0.56F);
    }
}
