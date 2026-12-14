package committee.nova.mods.avaritia.client.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InfinityBucketEmptyLayoutTest {
    @Test
    void emptyAndFilteredHintsStayBelowTitleAndInsideList() {
        // The English hint wraps to five lines at the default 208 px text width.
        for (int lines : new int[]{1, 5, 6, 4, 1}) {
            var layout = InfinityBucketScreen.EmptyLayout.fit(72, 9, lines);
            assertTrue(layout.titleY() > 0);
            assertTrue(layout.titleY() + 9 < layout.hintY());
            assertTrue(layout.hintY() + lines * 9 < 72, "clipped hint, lines = " + lines);
            if (lines == 1) {
                assertEquals(14, layout.titleY());
                assertEquals(32, layout.hintY());
            }
        }
        var smaller = InfinityBucketScreen.EmptyLayout.fit(64, 10, 5);
        assertTrue(smaller.titleY() + 10 < smaller.hintY());
        assertTrue(smaller.hintY() + 50 < 64);
    }
}
