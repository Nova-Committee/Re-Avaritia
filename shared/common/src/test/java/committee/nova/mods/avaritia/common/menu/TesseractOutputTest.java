package committee.nova.mods.avaritia.common.menu;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TesseractOutputTest {
    @Test
    void countsAllCompletedRecipesExactlyOnce() {
        assertEquals(Collections.nCopies(8, 64), split(512, 64));
        assertEquals(List.of(16, 16, 16, 3), split(51, 16));
        assertEquals(List.of(7, 2), split(9, 7));
        assertEquals(List.of(1, 1, 1), split(3, 1));
        assertEquals(List.of(4), split(4, 64));
        assertEquals(List.of(), split(0, 64));
        assertThrows(IllegalArgumentException.class, () -> split(1, 0));
    }

    private static List<Integer> split(int total, int limit) {
        List<Integer> stacks = new ArrayList<>();
        TesseractOutput.split(total, limit, stacks::add);
        return stacks;
    }
}
