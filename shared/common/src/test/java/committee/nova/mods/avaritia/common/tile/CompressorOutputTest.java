package committee.nova.mods.avaritia.common.tile;

import org.junit.jupiter.api.Test;

import static committee.nova.mods.avaritia.common.tile.CompressorOutput.mergedCount;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CompressorOutputTest {
    @Test
    void commitsOnlyTheWholeBatch() {
        assertEquals(3, mergedCount(3, 1, 0, 64, 64));
        assertEquals(6, mergedCount(3, 2, 0, 64, 64));
        assertEquals(64, mergedCount(3, 2, 58, 64, 64));
        assertEquals(0, mergedCount(3, 2, 59, 64, 64));
        assertEquals(64, mergedCount(1, 2, 62, 64, 64));
        assertEquals(0, mergedCount(1, 2, 63, 64, 64));
        assertEquals(0, mergedCount(1, 2, 64, 64, 64));
    }

    @Test
    void bonusIsBoundedByItemAndSlotEvenWhenEmpty() {
        assertEquals(1, mergedCount(1, 2, 0, 1, 64));
        assertEquals(0, mergedCount(1, 2, 1, 1, 64));
        assertEquals(16, mergedCount(9, 2, 0, 16, 64));
        assertEquals(0, mergedCount(9, 2, 1, 16, 64));
        assertEquals(64, mergedCount(48, 2, 0, 99, 64));
        assertEquals(0, mergedCount(48, 2, 1, 99, 64));
        assertEquals(64, mergedCount(2, Integer.MAX_VALUE, 0, 64, 64));
    }

    @Test
    void rejectsInvalidRecipesAndOverfullHistoryWithoutWrapping() {
        for (int n : new int[]{Integer.MIN_VALUE, -1, 0, 17, Integer.MAX_VALUE}) {
            assertEquals(0, mergedCount(n, 2, 0, 16, 64));
        }
        assertEquals(0, mergedCount(5, 2, 0, 64, 4));
        assertEquals(0, mergedCount(1, 0, 0, 64, 64));
        assertEquals(0, mergedCount(1, -1, 0, 64, 64));
        assertEquals(0, mergedCount(1, 2, -1, 64, 64));
        assertEquals(0, mergedCount(1, 2, 65, 64, 64));
        assertEquals(0, mergedCount(1, 2, Integer.MAX_VALUE, 64, 64));
    }
}
