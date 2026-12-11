package committee.nova.mods.avaritia.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ReloadListenerOrderTest {
    @Test
    void preservesPriorListenersAndAddsOwnListenerOnce() {
        var original = List.of("third-party-pre", "tags", "recipes", "third-party-post");
        var listeners = ReloadListenerOrder.insertAfter(original, "tags", "singularities");
        assertEquals(List.of("third-party-pre", "tags", "singularities", "recipes", "third-party-post"), listeners);
        assertSame(listeners, ReloadListenerOrder.insertAfter(listeners, "tags", "singularities"));
        assertEquals(List.of("singularities", "third-party-post"),
                ReloadListenerOrder.insertAfter(List.of("third-party-post"), "missing tags", "singularities"));
    }
}
