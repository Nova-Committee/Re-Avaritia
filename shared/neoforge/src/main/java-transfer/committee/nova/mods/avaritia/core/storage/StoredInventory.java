package committee.nova.mods.avaritia.core.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;

import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToLongFunction;

/** Validate the disk representation before permissive numeric conversions or live capacity limits apply. */
public final class StoredInventory {
    private static final Set<String> ENTRY = Set.of("resource", "amount");
    private static final Set<String> RESOURCE = Set.of("id", "components");

    private StoredInventory() {}

    public static void channels(CompoundTag root, Consumer<CompoundTag> check) {
        fields(root, Set.of("channels", "legacy_imported"));
        if (root.contains("legacy_imported")) integer(root.get("legacy_imported"), "legacy_imported", 0, 1);
        for (Tag entry : list(root, "channels")) check.accept(entry.asCompound().orElseThrow());
    }

    public static void fields(CompoundTag tag, Set<String> expected) {
        for (String key : tag.keySet()) {
            if (!expected.contains(key)) throw new IllegalArgumentException("Unsupported inventory field " + key);
        }
    }

    public static void uuid(CompoundTag tag, String key) {
        if (tag.get(key) instanceof IntArrayTag) return; // UUIDUtil checks the length.
        if (tag.get(key) instanceof ListTag list && list.size() == 4) {
            for (Tag entry : list) integer(entry, key, Integer.MIN_VALUE, Integer.MAX_VALUE);
            return;
        }
        throw new IllegalArgumentException("Invalid inventory UUID " + key);
    }

    public static void integer(Tag tag, String key, long min, long max) {
        if (!(tag instanceof NumericTag number) || tag.getId() > Tag.TAG_LONG
                || number.longValue() < min || number.longValue() > max) {
            throw new IllegalArgumentException("Invalid integer for " + key + ": " + tag);
        }
    }

    private static ListTag list(CompoundTag tag, String key) {
        if (!tag.contains(key)) return new ListTag();
        return tag.getList(key).orElseThrow(() -> new IllegalArgumentException("Expected a list for " + key));
    }

    public static void resources(CompoundTag data, String key) {
        for (Tag row : list(data, key)) {
            var entry = row.asCompound().orElseThrow();
            fields(entry, ENTRY);
            integer(entry.get("amount"), key, 1, Long.MAX_VALUE);
            var resource = entry.getCompound("resource").orElseThrow();
            fields(resource, RESOURCE);
        }
    }

    /** Count distinct keys and reject overflow before the live handlers can saturate or truncate. */
    public static <E, R> int variants(List<E> entries, Function<E, R> key, ToLongFunction<E> amount) {
        var totals = new HashMap<R, Long>();
        for (E entry : entries) totals.merge(key.apply(entry), amount.applyAsLong(entry), Math::addExact);
        return totals.size();
    }
}
