package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelMath;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class ModeWheelSurfaceTest {
    private final ModeWheelSurface surface = new ModeWheelSurface();

    private int[][] render(int count, int scale, int selected, int checked, double opacity) {
        int[][] pixels = new int[264][264];
        boolean[] active = new boolean[count];
        if (checked >= 0) active[checked] = true;
        var layout = ModeWheelMath.layout(854 / scale, 480 / scale, count);
        surface.draw((x, y, right, bottom, color) -> {
            assertEquals(y + 1, bottom);
            assertTrue(x < right);
            for (; x < right; x++) {
                assertEquals(0, pixels[y + 132][x + 132], "overlapping fills");
                pixels[y + 132][x + 132] = color;
            }
        }, layout, scale, active, selected, opacity);
        return pixels;
    }

    @Test
    void outerAndInnerEdgesBlendAtFramebufferResolution() {
        var pixels = render(8, 1, -1, -1, 1);
        assertArrayEquals(pixels, render(8, 2, -1, -1, 1));
        var outerAlpha = new HashSet<Integer>();
        var hubColors = new HashSet<Integer>();
        for (int y = -132; y < 132; y++) {
            for (int x = -132; x < 132; x++) {
                int color = pixels[y + 132][x + 132];
                double distance = Math.hypot(x + 0.5, y + 0.5);
                if (distance > 130.1) assertEquals(0, color);
                if (distance < 129.1) assertTrue((color >>> 24) >= 240, "hole inside disk");
                if (distance >= 129.1 && distance <= 130.1) outerAlpha.add(color >>> 24);
                if (Math.abs(distance - 129.6 * 0.36) <= 1.5) hubColors.add(color);
            }
        }
        assertTrue(outerAlpha.size() >= 32);
        assertTrue(hubColors.size() >= 32);
    }

    @Test
    void hoverFadesInsideSpokesAndNeverCrossesGapsOrHub() {
        for (int count : new int[]{2, 3, 4, 8}) {
            var layout = ModeWheelMath.layout(854, 480, count);
            var normal = render(count, 1, -1, -1, 1);
            for (int index = 0; index < count; index++) {
                var hover = render(count, 1, index, -1, 1);
                var edgeColors = new HashSet<Integer>();
                for (int y = -132; y < 132; y++) {
                    for (int x = -132; x < 132; x++) {
                        int color = hover[y + 132][x + 132];
                        if (color == normal[y + 132][x + 132]) continue;
                        assertEquals(index, ModeWheelMath.sector(x + 0.5, y + 0.5, 0, 0, count,
                                layout.innerRadius(), layout.outerRadius(), layout.gapRadians()));
                        double distance = Math.hypot(x + 0.5, y + 0.5);
                        if (distance > 50 && distance < 125) edgeColors.add(color);
                    }
                }
                assertTrue(edgeColors.size() > 8, "hard sector boundary");
            }
        }
    }

    @Test
    void cachedShapePicksUpNewHandHoverAndFade() {
        int normal = render(4, 2, -1, -1, 1)[72][192];
        int saved = render(4, 2, -1, 0, 1)[72][192];
        int hover = render(4, 2, 0, 0, 1)[72][192];
        assertNotEquals(normal, saved);
        assertNotEquals(saved, hover);
        assertEquals(normal, render(4, 2, 2, 1, 1)[72][192]);
        assertEquals((hover >>> 24) / 2.0, render(4, 2, 0, -1, 0.5)[72][192] >>> 24, 0.5);
        assertEquals(0, render(4, 2, 0, 0, 0)[72][192]);
    }
}
