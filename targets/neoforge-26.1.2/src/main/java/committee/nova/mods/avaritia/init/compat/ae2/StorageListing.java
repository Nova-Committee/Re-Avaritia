package committee.nova.mods.avaritia.init.compat.ae2;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.me.storage.NetworkStorage;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** One network's contributions before its parent storage bus applies its partition. */
public final class StorageListing {
    private static final ThreadLocal<StorageListing> REQUEST = new ThreadLocal<>();
    private final Object network;
    private final Set<AEKey> backedKeys = new HashSet<>();
    private final Map<Object, KeyCounter> contents = new IdentityHashMap<>();

    private StorageListing(Object network) {
        this.network = network;
    }

    public static StorageListing forNetwork(Object network) {
        var request = REQUEST.get();
        if (request != null && request.network == network) return request;
        return new StorageListing(network);
    }

    public void collect(Object identity, KeyCounter out, Consumer<KeyCounter> readBus) {
        var visible = new KeyCounter();
        if (!(identity instanceof NetworkStorage)) {
            readBus.accept(visible);
            include(identity, visible, visible);
            return;
        }

        // The bus may allocate its own temporary counter. Match the delegated network, not that counter.
        var child = new StorageListing(identity);
        var previous = REQUEST.get();
        REQUEST.set(child);
        try {
            readBus.accept(visible);
        } finally {
            if (previous == null) REQUEST.remove();
            else REQUEST.set(previous);
        }
        // A filtered-out backing store must not change the multiplicity of native cells.
        if (child.backedKeys.isEmpty()) {
            out.addAll(visible);
            return;
        }
        for (var entry : visible) {
            if (!child.backedKeys.contains(entry.getKey())) out.add(entry.getKey(), entry.getLongValue());
        }
        child.contents.forEach((storage, stacks) -> include(storage, stacks, visible));
    }

    private void include(Object storage, KeyCounter stacks, KeyCounter visible) {
        if (stacks.isEmpty() || visible.isEmpty()) return;
        if (stacks == visible && contents.putIfAbsent(storage, stacks) == null) return;
        var known = contents.computeIfAbsent(storage, ignored -> new KeyCounter());
        for (var entry : stacks) {
            var key = entry.getKey();
            if (visible.get(key) != 0 && known.get(key) == 0) {
                known.set(key, entry.getLongValue());
            }
        }
    }

    public void finish(KeyCounter out) {
        boolean nested = REQUEST.get() == this;
        KeyCounter cells = null;
        for (var stacks : contents.values()) {
            for (var entry : stacks) {
                var key = entry.getKey();
                long count = out.get(key);
                // Capture the ordinary contribution before the first addition for this key.
                // Once saturated, a total cannot be split back into its original amounts.
                if (nested && backedKeys.add(key) && count != 0) {
                    if (cells == null) cells = new KeyCounter();
                    cells.set(key, count);
                }
                long amount = entry.getLongValue();
                if (amount > 0 && count > Long.MAX_VALUE - amount) out.set(key, Long.MAX_VALUE);
                else out.add(key, amount);
            }
        }
        if (cells != null) contents.put(network, cells);
    }
}
