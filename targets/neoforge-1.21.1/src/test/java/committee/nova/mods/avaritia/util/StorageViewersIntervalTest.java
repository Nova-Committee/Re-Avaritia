package committee.nova.mods.avaritia.util;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageViewersIntervalTest {
    @Test
    void automaticChannelUpdatesUseTheCurrentConfiguredIntervalWithAFourTickMinimum() {
        var configuredTicks = new AtomicInteger(9);
        var channel = new StorageViewers<String>((players, changes) -> {}, configuredTicks::get);
        var chest = new StorageViewers<String>((players, changes) -> {});

        assertFalse(channel.isAutomaticUpdateDue(4));
        assertFalse(channel.isAutomaticUpdateDue(8));
        assertTrue(channel.isAutomaticUpdateDue(9));
        assertTrue(channel.isAutomaticUpdateDue(18));
        assertTrue(chest.isAutomaticUpdateDue(4));
        assertFalse(chest.isAutomaticUpdateDue(9));

        configuredTicks.set(1);
        assertFalse(channel.isAutomaticUpdateDue(1));
        assertFalse(channel.isAutomaticUpdateDue(3));
        assertTrue(channel.isAutomaticUpdateDue(4));
        assertTrue(channel.isAutomaticUpdateDue(8));
    }
}
