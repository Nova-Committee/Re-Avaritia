package committee.nova.mods.avaritia.init.compat.ae2;

import appeng.api.stacks.KeyCounter;
import appeng.me.storage.NetworkStorage;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** One network's contributions before its parent storage bus applies its partition. */
public final class StorageListing {
    private static final ThreadLocal<StorageListing> REQUEST = new ThreadLocal<>();
    private final Object network;
    private final Set<Object> exposedNetworks;
    private final Map<Object, KeyCounter> contents = new IdentityHashMap<>();
    private boolean hasBackingStorage;

    private StorageListing(Object network, Set<Object> exposedNetworks) {
        this.network = network;
        this.exposedNetworks = exposedNetworks;
    }

    public static StorageListing forNetwork(Object network) {
        var request = REQUEST.get();
        if (request != null && request.network == network) return request;
        return new StorageListing(network, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    public static boolean revisiting(Object network) {
        var request = REQUEST.get();
        return request != null && request.network == network && request.exposedNetworks.contains(network);
    }

    public void collect(Object identity, KeyCounter out, Consumer<KeyCounter> readBus) {
        var visible = new KeyCounter();
        if (!(identity instanceof NetworkStorage)) {
            readBus.accept(visible);
            hasBackingStorage = true;
            include(identity, visible, visible);
            return;
        }

        // The bus may allocate its own temporary counter. Match the delegated network, not that counter.
        var child = new StorageListing(identity, exposedNetworks);
        var previous = REQUEST.get();
        REQUEST.set(child);
        try {
            readBus.accept(visible);
        } finally {
            if (previous == null) REQUEST.remove();
            else REQUEST.set(previous);
        }
        if (!child.hasBackingStorage) {
            // Retain AE2's own multiplicity and arithmetic for ordinary subnet paths.
            out.addAll(visible);
            return;
        }
        hasBackingStorage = true;
        // Only keys that survived this bus may contribute. Never mark a hidden key as seen.
        child.contents.forEach((storage, stacks) -> include(storage, stacks, visible));
    }

    private void include(Object storage, KeyCounter stacks, KeyCounter visible) {
        if (stacks == visible && contents.putIfAbsent(storage, stacks) == null) return;
        var known = contents.computeIfAbsent(storage, ignored -> new KeyCounter());
        for (var entry : stacks) {
            var key = entry.getKey();
            if (visible.get(key) != 0 && known.get(key) == 0) known.set(key, entry.getLongValue());
        }
    }

    public void finish(KeyCounter out) {
        // Preserve independent cell amounts before saturating. Subtraction from MAX loses provenance.
        KeyCounter cells = null;
        if (hasBackingStorage && REQUEST.get() == this) {
            exposedNetworks.add(network);
            if (!out.isEmpty()) {
                cells = new KeyCounter();
                cells.addAll(out);
            }
        }
        for (var stacks : contents.values()) {
            for (var entry : stacks) {
                var key = entry.getKey();
                long amount = entry.getLongValue();
                if (amount > 0 && out.get(key) > Long.MAX_VALUE - amount) out.set(key, Long.MAX_VALUE);
                else out.add(key, amount);
            }
        }
        if (cells != null) contents.put(network, cells);
    }
}
