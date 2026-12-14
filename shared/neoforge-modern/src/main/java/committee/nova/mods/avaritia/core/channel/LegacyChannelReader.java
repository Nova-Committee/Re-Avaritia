package committee.nova.mods.avaritia.core.channel;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Reads a complete classic channel before any part of the import becomes playable. */
final class LegacyChannelReader {
    private static final String FE = "avaritia:forge_energy";
    private static final Set<String> FIELDS = Set.of("items", "fluids", "energies", "generation", "name");

    private LegacyChannelReader() {}

    static StoredChannel read(ChannelInfo reference, Path file) throws IOException {
        try {
            return decode(reference, NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()));
        } catch (IOException | RuntimeException cause) {
            throw new IOException("Cannot import legacy Tesseract channel " + file, cause);
        }
    }

    static StoredChannel decode(ChannelInfo reference, CompoundTag root) {
        for (String key : root.keySet()) {
            if (!FIELDS.contains(key)) throw new IllegalArgumentException("Unsupported legacy field " + key);
        }
        String name = text(root, "name", Channel.DEFAULT_NAME);
        String generation = text(root, "generation", "");
        Map<ItemResource, Long> items = new LinkedHashMap<>();
        amounts(root, "items").forEach((key, amount) -> {
            Identifier id = Identifier.tryParse(key);
            if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
                throw new IllegalArgumentException("Unknown legacy item " + key);
            }
            var resource = ItemResource.of(BuiltInRegistries.ITEM.getValue(id));
            if (resource.isEmpty()) throw new IllegalArgumentException("Empty legacy item " + key);
            items.merge(resource, amount, Math::addExact);
        });
        Map<FluidResource, Long> fluids = new LinkedHashMap<>();
        amounts(root, "fluids").forEach((key, amount) -> {
            Identifier id = Identifier.tryParse(key);
            if (id == null || !BuiltInRegistries.FLUID.containsKey(id)) {
                throw new IllegalArgumentException("Unknown legacy fluid " + key);
            }
            var resource = FluidResource.of(BuiltInRegistries.FLUID.getValue(id));
            if (resource.isEmpty()) throw new IllegalArgumentException("Empty legacy fluid " + key);
            fluids.merge(resource, amount, Math::addExact);
        });
        Map<String, Long> energies = amounts(root, "energies");
        if ((long) items.size() + fluids.size() + energies.size() > Channel.MAX_VARIANTS) {
            throw new IllegalArgumentException("Legacy channel exceeds supported variant count");
        }
        Long fe = energies.remove(FE);
        var data = new Channel.Data(name,
                items.entrySet().stream().map(e -> new Channel.ItemEntry(e.getKey(), e.getValue())).toList(),
                fluids.entrySet().stream().map(e -> new Channel.FluidEntry(e.getKey(), e.getValue())).toList(),
                fe == null ? 0L : fe);
        return new StoredChannel(reference, data, generation, energies);
    }

    private static String text(CompoundTag root, String key, String fallback) {
        if (!root.contains(key)) return fallback;
        return root.getString(key).orElseThrow(() -> new IllegalArgumentException("Expected a string for " + key));
    }

    static Map<String, Long> amounts(CompoundTag root, String field) {
        Map<String, Long> entries = new LinkedHashMap<>();
        if (!root.contains(field)) return entries;
        if (!(root.get(field) instanceof CompoundTag map)) {
            throw new IllegalArgumentException("Expected a compound for " + field);
        }
        for (var entry : map.entrySet()) {
            if (!(entry.getValue() instanceof LongTag amount) || amount.longValue() <= 0) {
                throw new IllegalArgumentException("Expected a positive long for " + field + " key " + entry.getKey());
            }
            entries.put(entry.getKey(), amount.longValue());
        }
        return entries;
    }
}
