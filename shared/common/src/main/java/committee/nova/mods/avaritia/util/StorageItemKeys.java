package committee.nova.mods.avaritia.util;

import net.minecraft.world.item.Item;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;

/** Indexes the persisted text keys without re-encoding an item's variant on each transfer. */
public final class StorageItemKeys<T> {
    private static final BigInteger MAX_DISPLAY = BigInteger.valueOf(Integer.MAX_VALUE);
    private final Map<Variant<T>, LinkedHashSet<String>> variants = new HashMap<>();
    private final Map<String, Variant<T>> byKey = new HashMap<>();
    private final Map<String, BigInteger> totals = new HashMap<>();

    public String find(Item item, T data) {
        var keys = variants.get(new Variant<>(item, data));
        return keys == null ? null : keys.iterator().next();
    }

    public void add(String key, Item item, T data) {
        if (byKey.containsKey(key)) return;
        var variant = new Variant<>(item, data);
        byKey.put(key, variant);
        variants.computeIfAbsent(variant, ignored -> new LinkedHashSet<>()).add(key);
    }

    public void remove(String key) {
        var variant = byKey.remove(key);
        if (variant == null) return;
        var keys = variants.get(variant);
        keys.remove(key);
        if (keys.isEmpty()) variants.remove(variant);
    }

    public void changeAmount(String key, long before, long after) {
        if (before == after) return;
        int separator = key.indexOf('#');
        String base = separator < 0 ? key : key.substring(0, separator);
        BigInteger total = totals.getOrDefault(base, BigInteger.ZERO).add(BigInteger.valueOf(after - before));
        if (total.signum() == 0) totals.remove(base);
        else totals.put(base, total);
    }

    public int amount(String base) {
        return totals.getOrDefault(base, BigInteger.ZERO).min(MAX_DISPLAY).intValue();
    }

    public void clear() {
        variants.clear();
        byKey.clear();
        totals.clear();
    }

    private record Variant<T>(Item item, T data) {}
}
