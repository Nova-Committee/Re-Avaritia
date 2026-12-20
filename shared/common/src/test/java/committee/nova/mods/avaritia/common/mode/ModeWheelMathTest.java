package committee.nova.mods.avaritia.common.mode;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModeWheelMathTest {
    @Test
    void mapsCardinalDirectionsToStableSectors() {
        assertEquals(0, ModeWheelMath.sector(0.0D, -100.0D, 0.0D, 0.0D, 4, 10.0D));
        assertEquals(1, ModeWheelMath.sector(100.0D, 0.0D, 0.0D, 0.0D, 4, 10.0D));
        assertEquals(2, ModeWheelMath.sector(0.0D, 100.0D, 0.0D, 0.0D, 4, 10.0D));
        assertEquals(3, ModeWheelMath.sector(-100.0D, 0.0D, 0.0D, 0.0D, 4, 10.0D));
    }

    @Test
    void deadZoneAndEmptyWheelCancel() {
        assertEquals(-1, ModeWheelMath.sector(5.0D, 5.0D, 0.0D, 0.0D, 8, 10.0D));
        assertEquals(-1, ModeWheelMath.sector(100.0D, 0.0D, 0.0D, 0.0D, 0, 10.0D));
    }

    @Test
    void radialRingSharesInnerOuterAndGapBoundaries() {
        assertEquals(0, ModeWheelMath.sector(0.0D, -100.0D, 0.0D, 0.0D, 4, 50.0D, 150.0D, 0.0D));
        assertEquals(-1, ModeWheelMath.sector(0.0D, -20.0D, 0.0D, 0.0D, 4, 50.0D, 150.0D, 0.0D));
        assertEquals(-1, ModeWheelMath.sector(0.0D, -200.0D, 0.0D, 0.0D, 4, 50.0D, 150.0D, 0.0D));
        assertEquals(-1, ModeWheelMath.sector(100.0D, 0.0D, 0.0D, 0.0D, 4, 50.0D, 150.0D, 0.1D));
    }

    @Test
    void catalogueKeepsPickaxeGroupsIndependent() {
        ModeWheelCatalog.ItemSpec pickaxe = ModeWheelCatalog.item("infinity_pickaxe").orElseThrow();
        assertEquals(2, pickaxe.groups().size());
        assertEquals(2, pickaxe.group("mining").orElseThrow().modes().size());
        assertEquals(2, pickaxe.group("collection").orElseThrow().modes().size());
        assertEquals(true, pickaxe.contains("mining", "infinity_pickaxe_hammer"));
        assertEquals(false, pickaxe.contains("mining", "infinity_pickaxe_silk_touch"));
    }
}
