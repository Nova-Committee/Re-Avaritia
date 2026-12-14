package committee.nova.mods.avaritia.common.menu;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChestLockDataTest {
    @Test
    void updatesAreIdempotentRelativeToTheOpeningSnapshot() {
        for (boolean initial : new boolean[]{false, true}) {
            var display = new AtomicBoolean(initial);
            var slot = new ChestLockData(null, UUID.randomUUID(), UUID.randomUUID(), initial, () -> true, display::set);
            assertEquals(0, slot.get());
            for (int value : new int[]{1, 1, 0, 0, 1, 0}) {
                slot.set(value);
                assertEquals(value == 0 ? initial : !initial, display.get());
                assertEquals(value, slot.get());
            }
        }
    }
}
