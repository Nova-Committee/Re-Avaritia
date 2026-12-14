package committee.nova.mods.avaritia.client.screen;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TesseractCountTest {
    @Test
    void normalFontKeepsOnePhysicalPixelWithoutCrossingTheDivider() {
        assertEquals(new TesseractCount(0.5F, 0), TesseractCount.fit(1F, 1280, 800, 640, 400, 30));
        for (int scale = 1; scale <= 5; scale++) {
            for (int h = 240; h <= 282; h++) {
                float panel = TesseractPanel.fit(427, h).scale();
                for (int width : new int[]{6, 12, 18, 20, 26, 30, 32}) {
                    int pixels = h * scale - 1;
                    var label = TesseractCount.fit(panel, 427 * scale, pixels, 427, h, width);
                    assertTrue(label.scale() * panel * pixels / h >= 0.99999F);
                    if (label.columns() == 0) assertTrue(label.scale() * width <= 16);
                    else assertTrue(label.columns() * 4 * label.scale() <= 16.00001F);
                    if (scale >= 2 && width <= 26) assertEquals(0, label.columns());
                }
            }
        }
    }

    @Test
    void compactLabelsHaveDistinctStrokesAndFitAtMinimumGuiSize() {
        var label = TesseractCount.fit(240F / 281, 320, 240, 320, 240, 30);
        assertEquals(3, label.columns());
        Set<Set<Integer>> glyphs = new HashSet<>();
        for (char symbol : "0123456789.-mBKMGTPEAX".toCharArray()) {
            Set<Integer> pixels = raster(label, String.valueOf(symbol));
            assertFalse(pixels.isEmpty());
            assertTrue(glyphs.add(pixels), "duplicate glyph " + symbol);
            if (symbol == '.') assertEquals(1, pixels.size());
            if (symbol == '-') assertEquals(3, pixels.size());
        }
        for (String value : new String[]{"1.20", "999mB", "-1.20K", "12.3M", "MAX", "789", "9.22E"}) {
            int expected = value.chars().map(c -> raster(label, String.valueOf((char) c)).size()).sum();
            assertEquals(expected, raster(label, value).size(), value);
        }
    }

    private static Set<Integer> raster(TesseractCount label, String value) {
        Set<Integer> pixels = new HashSet<>();
        label.compact(value, (x, y, right, bottom, color) -> {
            assertTrue(x >= -12 && right <= 0 && y >= -12 && bottom <= 0);
            if (color == -1) for (int i = x; i < right; i++) pixels.add(y * 16 + i);
        });
        return pixels;
    }
}
