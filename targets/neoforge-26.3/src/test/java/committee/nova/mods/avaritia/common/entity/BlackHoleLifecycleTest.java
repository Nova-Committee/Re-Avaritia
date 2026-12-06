package committee.nova.mods.avaritia.common.entity;

import committee.nova.mods.avaritia.init.config.ModConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlackHoleLifecycleTest {
    @Test
    void configDefinesEntityBlockAndMatterLimitsSeparately() {
        assertEquals(12, ModConfig.endestPearlEntityRadius.getDefault());
        assertEquals(6, ModConfig.endestPearlBlockRadius.getDefault());
        assertEquals(64, ModConfig.endestPearlAbsorptionLimit.getDefault());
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
