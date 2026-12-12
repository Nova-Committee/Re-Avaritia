package committee.nova.mods.avaritia.init.compat.ae2;

import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.me.storage.NetworkStorage;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.LongSupplier;

/** Carries exhausted backing stores only across a matching simulated subnet operation. */
public final class StorageQuote {
    private static final ThreadLocal<StorageQuote> REQUEST = new ThreadLocal<>();
    private final AEKey key;
    private final IActionSource source;
    private final boolean inserting;
    private final Set<Object> exhausted = Collections.newSetFromMap(new IdentityHashMap<>());
    private Object expectedNetwork;
    private int backingVisits;

    private StorageQuote(AEKey key, IActionSource source, boolean inserting) {
        this.key = key;
        this.source = source;
        this.inserting = inserting;
    }

    public static StorageQuote forNetwork(Object network, AEKey key, IActionSource source, boolean inserting) {
        var request = REQUEST.get();
        // A preference probe may simulate an extraction while AE2 is routing an insertion.
        if (request != null && request.expectedNetwork == network && request.inserting == inserting
                && request.source == source && request.key.equals(key)) return request;
        return new StorageQuote(key, source, inserting);
    }

    public long simulate(Object identity, long amount, boolean voidOverflow, LongSupplier readBus) {
        int before = backingVisits;
        if (!voidOverflow && exhausted.contains(identity)) {
            backingVisits++;
            return 0;
        }
        long accepted;
        if (identity instanceof NetworkStorage) {
            var previous = REQUEST.get();
            var parent = expectedNetwork;
            expectedNetwork = identity;
            REQUEST.set(this);
            try {
                accepted = readBus.getAsLong();
            } finally {
                expectedNetwork = parent;
                if (previous == null) REQUEST.remove();
                else REQUEST.set(previous);
            }
        } else {
            backingVisits++;
            accepted = readBus.getAsLong();
        }
        // Leave native-only subnets alone. Zero can mean a partition rejection and a full quote ends the request.
        if (backingVisits != before && accepted > 0 && accepted < amount) exhausted.add(identity);
        return accepted;
    }
}
