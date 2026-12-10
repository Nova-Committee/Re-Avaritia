package committee.nova.mods.avaritia.util;

import java.util.ArrayList;
import java.util.List;

public final class ReloadListenerOrder {
    private ReloadListenerOrder() {
    }

    public static <T> List<T> insertAfter(List<T> listeners, T anchor, T listener) {
        if (listeners.contains(listener)) {
            return listeners;
        }
        var updated = new ArrayList<>(listeners);
        updated.add(updated.indexOf(anchor) + 1, listener);
        return List.copyOf(updated);
    }
}
