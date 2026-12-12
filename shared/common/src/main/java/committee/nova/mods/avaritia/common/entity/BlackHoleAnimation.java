package committee.nova.mods.avaritia.common.entity;

import net.minecraft.util.Mth;

/** Keeps render time continuous as server updates arrive at irregular intervals. */
final class BlackHoleAnimation {
    private float previousAge = -1.0F;
    private float age;
    private float previousEvaporation = -1.0F;
    private float evaporation = -1.0F;
    private double particleAngle;

    void tick(int serverAge, int serverEvaporation, int activity) {
        previousAge = previousAge < 0.0F ? Math.max(0, serverAge - 1) : age;
        age = advance(previousAge, serverAge);
        if (serverEvaporation >= 0) {
            previousEvaporation = evaporation < 0.0F ? Math.max(0, serverEvaporation - 1) : evaporation;
            evaporation = Math.min(BlackHoleLifecycle.EVAPORATION_TICKS, advance(previousEvaporation, serverEvaporation));
        }
        particleAngle += 0.16 + activity * 0.009;
    }

    private static float advance(float value, int serverTick) {
        // Track the latest authoritative tick without stopping or jumping when a packet arrives late.
        float correction = (serverTick - value - 1.0F) * 0.15F;
        return value + 1.0F + Math.max(-0.25F, Math.min(0.25F, correction));
    }

    float age(int serverAge, float partialTick) {
        return previousAge < 0.0F ? serverAge : Mth.lerp(partialTick, previousAge, age);
    }

    float evaporation(int serverEvaporation, float partialTick) {
        if (previousEvaporation < 0.0F) {
            return BlackHoleLifecycle.evaporationProgress(serverEvaporation, 0.0F);
        }
        return Mth.lerp(partialTick, previousEvaporation, evaporation) / BlackHoleLifecycle.EVAPORATION_TICKS;
    }

    double particleAngle() {
        return particleAngle;
    }
}
