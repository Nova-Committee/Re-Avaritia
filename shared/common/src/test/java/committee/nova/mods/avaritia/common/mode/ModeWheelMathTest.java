package committee.nova.mods.avaritia.common.mode;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    void layoutFollowsLogicalHudSizeAndCrowding() {
        ModeWheelMath.Layout normal = ModeWheelMath.layout(854, 480, 4);
        ModeWheelMath.Layout scaled = ModeWheelMath.layout(427, 240, 4);
        ModeWheelMath.Layout crowded = ModeWheelMath.layout(854, 480, 12);

        assertTrue(scaled.outerRadius() < normal.outerRadius());
        assertTrue(scaled.innerRadius() < normal.innerRadius());
        assertTrue(crowded.outerRadius() < normal.outerRadius());
        assertEquals(normal.outerRadius() * 0.36D, normal.innerRadius(), 0.0001D);
        assertEquals(normal.outerRadius() + Math.max(5.0D, normal.outerRadius() * 0.045D), normal.backdropRadius(), 0.0001D);
    }

    @Test
    void layoutKeepsHitGeometryInsideRenderedRingAcrossCounts() {
        for (int count : new int[]{2, 3, 4, 6, 12}) {
            ModeWheelMath.Layout layout = ModeWheelMath.layout(854, 480, count);
            for (int index = 0; index < count; index++) {
                double angle = ModeWheelMath.sectorCenterAngle(index, count);
                double x = layout.centerX() + Math.cos(angle) * layout.nodeRadius();
                double y = layout.centerY() + Math.sin(angle) * layout.nodeRadius();
                assertEquals(index, ModeWheelMath.sector(x, y, layout.centerX(), layout.centerY(), count,
                        layout.innerRadius(), layout.outerRadius(), layout.gapRadians()));
            }
        }
    }

    @Test
    void longLabelsRespectTheWidthBudgetEvenAtSmallHudSizes() {
        for (int height : new int[]{240, 480, 720}) {
            var layout = ModeWheelMath.layout(854, height, 8);
            double width = layout.nodeRadius() * 0.76D;
            for (double textWidth : new double[]{20, 90, 300}) {
                double scale = ModeWheelMath.fitTextScale(textWidth, layout.textScale(), width);
                assertTrue(scale > 0 && scale <= layout.textScale());
                assertTrue(scale * textWidth <= width + 0.0001);
            }
        }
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

    @Test
    void everyModeHasAnExplicitStateOrSemanticFallbackIcon() {
        for (ModeWheelCatalog.ItemSpec item : ModeWheelCatalog.items().values()) {
            for (String mode : item.modes()) {
                ModeWheelCatalog.IconSpec icon = ModeWheelCatalog.icon(item.itemId(), mode);
                if (!icon.itemState()) assertTrue(!icon.fallbackItemId().isBlank());
            }
        }
        assertTrue(ModeWheelCatalog.icon("infinity_shield", "infinity_shield_defending").itemState());
        assertTrue(ModeWheelCatalog.icon("infinity_bow", "infinity_bow_tracer").itemState());
        assertTrue(ModeWheelCatalog.icon("infinity_spear", "infinity_spear_lunge").itemState());
        assertEquals("minecraft:fire_charge",
                ModeWheelCatalog.icon("blaze_sword", "fire_ball").fallbackItemId());
        assertEquals("minecraft:repeater",
                ModeWheelCatalog.icon("infinity_clock", "infinity_clock_4x").fallbackItemId());
    }
}
