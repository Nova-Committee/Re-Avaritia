package committee.nova.mods.avaritia.common.entity;

import committee.nova.mods.avaritia.init.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlackHoleLifecycleTest {
    @Test
    void configDefinesEntityBlockAndMatterLimitsSeparately() {
        assertEquals(8, ModConfig.endestPearlEntityRadius.getDefault());
        assertEquals(8, ModConfig.endestPearlBlockRadius.getDefault());
        assertEquals(256, ModConfig.endestPearlAbsorptionLimit.getDefault());
        assertEquals(160, ModConfig.endestPearlSuctionSpeed.getDefault());
        assertTrue(ModConfig.endestPearlSuctionSpeed.getSpec().test(25));
        assertTrue(ModConfig.endestPearlSuctionSpeed.getSpec().test(300));
        assertFalse(ModConfig.endestPearlSuctionSpeed.getSpec().test(24));
        assertFalse(ModConfig.endestPearlSuctionSpeed.getSpec().test(301));
        assertTrue(ModConfig.endestPearlBlockRadius.getSpec().test(0));
        assertFalse(ModConfig.endestPearlBlockRadius.getSpec().test(-1));
        assertFalse(ModConfig.endestPearlEntityRadius.getSpec().test(0));
        assertFalse(ModConfig.endestPearlAbsorptionLimit.getSpec().test(0));
    }

    @Test
    void suctionUsesSphereInsteadOfAnExpandedBox() {
        assertTrue(BlackHoleLifecycle.inside(5 * 5 + 3 * 3 + 4 * 4, 8));
        assertTrue(BlackHoleLifecycle.inside(8 * 8, 8));
        assertFalse(BlackHoleLifecycle.inside(6 * 6 + 6 * 6, 8));
    }

    @Test
    void blockScanSortsByDistanceFromFractionalCenter() {
        Vec3 center = new Vec3(0.2, 2.8, -0.35);
        var positions = BlackHoleLifecycle.blocksByDistance(center, 3);
        assertEquals(new BlockPos(0, 2, -1), positions.getFirst().position());
        var unique = new HashSet<BlockPos>();
        double previous = -1.0;
        for (var candidate : positions) {
            assertTrue(unique.add(candidate.position()));
            double distance = Vec3.atCenterOf(candidate.position()).distanceToSqr(center);
            assertTrue(distance >= previous && distance <= 9.0);
            assertEquals(distance, candidate.distanceSquared());
            previous = distance;
        }
        assertTrue(unique.contains(new BlockPos(0, 5, -1)));
        assertTrue(unique.contains(new BlockPos(0, 0, -1)));
        assertFalse(unique.contains(new BlockPos(-2, 5, -1)));
    }

    @Test
    void animationInterpolatesContinuouslyWhenServerTicksRepeatOrJump() {
        BlackHoleAnimation animation = new BlackHoleAnimation();
        float previousAge = 0.0F;
        for (int sample : new int[]{0, 1, 1, 5, 5, 6, 9, 10}) {
            animation.tick(sample, -1, 0);
            assertEquals(previousAge, animation.age(sample, 0.0F));
            float end = animation.age(sample, 1.0F);
            assertTrue(end - previousAge >= 0.74999F && end - previousAge <= 1.25001F);
            assertTrue(animation.age(sample, 0.5F) > previousAge);
            previousAge = end;
        }
        animation.tick(12, 0, 0);
        assertEquals(0.0F, animation.evaporation(0, 0.0F));
        float firstEnd = animation.evaporation(0, 1.0F);
        animation.tick(15, 3, 0);
        assertEquals(firstEnd, animation.evaporation(3, 0.0F));
        assertTrue(animation.evaporation(3, 0.5F) > firstEnd);
    }

    @Test
    void stackConsumptionStopsAtRemainingCapacity() {
        assertEquals(3, BlackHoleLifecycle.consume(2, 5, 64));
        assertEquals(0, BlackHoleLifecycle.consume(5, 5, 64));
        assertEquals(2, BlackHoleLifecycle.consume(2, 5, 2));
        assertFalse(BlackHoleLifecycle.shouldEvaporate(70, 4, 5));
        assertTrue(BlackHoleLifecycle.shouldEvaporate(70, 5, 5));
    }

    @Test
    void lifetimeAndThresholdBothLeaveTimeForEvaporationBeforeExplosion() {
        assertFalse(BlackHoleLifecycle.shouldEvaporate(143, 0, 64));
        assertTrue(BlackHoleLifecycle.shouldEvaporate(144, 0, 64));
        assertFalse(BlackHoleLifecycle.shouldExplode(0));
        assertFalse(BlackHoleLifecycle.shouldExplode(41));
        assertTrue(BlackHoleLifecycle.shouldExplode(42));
        assertEquals(0.5F, BlackHoleLifecycle.evaporationProgress(21, 0.0F));
    }

    @Test
    void saveReadsNewEvaporationTimerAndLegacyBoolean() {
        assertEquals(-1, BlackHoleLifecycle.savedEvaporation(95, false, -1));
        assertEquals(20, BlackHoleLifecycle.savedEvaporation(164, true, -1));
        assertEquals(12, BlackHoleLifecycle.savedEvaporation(60, false, 12));
        assertEquals(42, BlackHoleLifecycle.savedEvaporation(194, true, -1));
    }
}
