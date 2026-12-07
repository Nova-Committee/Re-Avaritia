package committee.nova.mods.avaritia.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
/** Shared lifecycle and range rules for the Endest Pearl. */
public final class BlackHoleLifecycle {
    public static final int DEFAULT_LIMIT = 256;
    public static final int DEFAULT_ENTITY_RADIUS = 8;
    public static final int DEFAULT_BLOCK_RADIUS = DEFAULT_ENTITY_RADIUS;
    public static final int DEFAULT_SPEED_PERCENT = 160;
    public static final int MIN_SPEED_PERCENT = 25;
    public static final int MAX_SPEED_PERCENT = 300;
    public static final int MAX_ENTITY_RADIUS = 32;
    public static final int MAX_BLOCK_RADIUS = 12;
    public static final int MAX_LIMIT = 4096;
    public static final double CENTER_HEIGHT = 1.55;
    public static final int ACTIVE_TICKS = 144;
    public static final int EVAPORATION_TICKS = 42;
    static final int ACTIVE = -1;

    private BlackHoleLifecycle() {
    }

    static boolean inside(double distanceSquared, double radius) {
        return distanceSquared <= radius * radius;
    }

    static List<NearbyBlock> blocksByDistance(Vec3 center, int range) {
        BlockPos min = BlockPos.containing(center.x - range, center.y - range, center.z - range);
        BlockPos max = BlockPos.containing(center.x + range, center.y + range, center.z + range);
        List<NearbyBlock> positions = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            double distanceSquared = Vec3.atCenterOf(pos).distanceToSqr(center);
            if (inside(distanceSquared, range)) {
                positions.add(new NearbyBlock(pos.immutable(), distanceSquared));
            }
        }
        positions.sort(Comparator.comparingDouble(NearbyBlock::distanceSquared));
        return positions;
    }

    record NearbyBlock(BlockPos position, double distanceSquared) { }

    static int consume(int absorbed, int limit, int available) {
        return Math.min(Math.max(0, limit - absorbed), available);
    }

    static boolean shouldEvaporate(int age, int absorbed, int limit) {
        return age >= ACTIVE_TICKS || absorbed >= limit;
    }

    static boolean shouldExplode(int evaporationTick) {
        return evaporationTick >= EVAPORATION_TICKS;
    }

    static int savedEvaporation(int age, boolean wasEvaporating, int storedTick) {
        if (storedTick >= 0) {
            return Math.min(storedTick, EVAPORATION_TICKS);
        }
        return wasEvaporating ? Math.max(0, Math.min(age - ACTIVE_TICKS, EVAPORATION_TICKS)) : ACTIVE;
    }

    static float evaporationProgress(int evaporationTick, float partialTick) {
        return evaporationTick < 0 ? 0.0F : Math.min(1.0F, (evaporationTick + partialTick) / EVAPORATION_TICKS);
    }
}
