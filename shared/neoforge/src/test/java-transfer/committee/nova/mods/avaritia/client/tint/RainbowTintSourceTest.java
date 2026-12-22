package committee.nova.mods.avaritia.client.tint;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@DisplayName("动态彩虹颜色")
class RainbowTintSourceTest {
    @Test
    @DisplayName("彩虹颜色保持不透明并随周期变化")
    void producesOpaqueChangingColors() {
        int start = RainbowTintSource.colorAt(0L);
        int halfCycle = RainbowTintSource.colorAt(9_000L);
        assertAll(
                () -> assertEquals(0xFFFF0000, start),
                () -> assertEquals(0xFF00FFFF, halfCycle),
                () -> assertEquals(0xFF000000, start & 0xFF000000),
                () -> assertNotEquals(start, halfCycle)
        );
    }
}
