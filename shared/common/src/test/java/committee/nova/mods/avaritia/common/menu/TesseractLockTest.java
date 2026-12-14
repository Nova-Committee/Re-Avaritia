package committee.nova.mods.avaritia.common.menu;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TesseractLockTest {
    @Test
    void differentDevicesAndRetiredViewersKeepTheirOwnState() {
        var first = new AtomicBoolean();
        var other = new AtomicBoolean();
        var current = new AtomicBoolean(true);
        var a = new TesseractLock(false, first::get, () -> true);
        var b = new TesseractLock(false, first::get, current::get);
        var c = new TesseractLock(false, other::get, () -> true);
        first.set(true);
        assertTrue(a.current());
        assertTrue(b.current());
        assertFalse(c.current());
        current.set(false);
        first.set(false);
        assertFalse(a.current());
        assertTrue(b.current());
        assertFalse(c.current());
        a.set(2);
        assertFalse(a.current());
    }

    @Test
    void subscriptionAcknowledgesBothOpeningValuesAndRetainsOldServerPrediction() {
        for (boolean start : new boolean[]{false, true}) {
            var locked = new AtomicBoolean(start);
            var server = new TesseractLock(start, locked::get, () -> true);
            var client = new TesseractLock(start, null, null);
            client.set(0);
            assertEquals(!start, client.icon(!start));
            assertNotEquals(0, server.get());
            client.set(server.get());
            assertEquals(start, client.icon(!start));
            locked.set(!start);
            client.set(server.get());
            client.set(3);
            assertEquals(!start, client.icon(start));
            locked.set(start);
            client.set(server.get());
            assertEquals(start, client.icon(!start));
        }
    }

    @Test
    void stableStateDoesNotResolveAChannel() {
        var checks = new AtomicInteger();
        var locked = new AtomicBoolean(false);
        var slot = new TesseractLock(false, locked::get, () -> checks.incrementAndGet() > 0);
        for (int i = 0; i < 100; i++) assertFalse(slot.current());
        assertEquals(0, checks.get());
        locked.set(true);
        for (int i = 0; i < 100; i++) assertTrue(slot.current());
        assertEquals(1, checks.get());
    }
}
