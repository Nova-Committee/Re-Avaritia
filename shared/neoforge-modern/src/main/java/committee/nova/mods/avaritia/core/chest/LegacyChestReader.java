package committee.nova.mods.avaritia.core.chest;

import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import committee.nova.mods.avaritia.core.chest.ChestHandler.StoredItem;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Decode one independent chest file completely before publishing any of its entries. */
final class LegacyChestReader {
    private static final int MINECRAFT_1_20_1_DATA_VERSION = 3465;
    private static final int MINECRAFT_1_21_1_DATA_VERSION = 3955;
    private final DynamicOps<Tag> ops;
    private final Map<ItemResource, Long> merged = new LinkedHashMap<>();

    private LegacyChestReader(MinecraftServer server) {
        ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    }

    static List<StoredItem> read(MinecraftServer server, CompoundTag data) {
        var reader = new LegacyChestReader(server);
        Tag items = data.get("items");
        if (items instanceof ListTag list) {
            if (data.contains("nbtData") || data.contains("components")) {
                throw new IllegalArgumentException("Unexpected identity maps alongside the item list");
            }
            for (int i = 0; i < list.size(); i++) {
                if (!(list.get(i) instanceof CompoundTag row)) {
                    throw new IllegalArgumentException("Expected a compound at items[" + i + "]");
                }
                reader.readRow(i, row);
            }
        } else if (items instanceof CompoundTag map) {
            CompoundTag tags = identityMap(data, "nbtData", map);
            CompoundTag snapshots = identityMap(data, "components", map);
            for (String key : map.keySet()) {
                long amount = positiveLong(map.get(key), key);
                try {
                    ItemStack stack = reader.readStack(key, tags, snapshots, data.contains("components"));
                    merge(reader.merged, ItemResource.of(stack), amount);
                } catch (RuntimeException cause) {
                    throw new IllegalArgumentException("Cannot import chest item " + key, cause);
                }
            }
        } else {
            throw new IllegalArgumentException("Missing or invalid chest items map or list");
        }
        return reader.merged.entrySet().stream().map(e -> new StoredItem(e.getKey(), e.getValue())).toList();
    }

    private void readRow(int index, CompoundTag row) {
        String key = "items[" + index + "] " + row.get("id");
        if (row.contains("tag") || row.contains("realCount") == row.contains("amount")) {
            throw new IllegalArgumentException("Expected a component item with a single quantity at " + key);
        }
        boolean itemSuper = row.contains("realCount");
        long amount = positiveLong(row.get(itemSuper ? "realCount" : "amount"), key);
        try {
            // ItemSuper serialized 1.21.1 components, including JSON-encoded text. The
            // compatibility form with "amount" already carries a current ItemResource.
            CompoundTag item = itemSuper ? upgrade(itemSuperStack(row), MINECRAFT_1_21_1_DATA_VERSION) : row;
            ItemResource resource = ItemResource.CODEC.parse(ops, item).getOrThrow();
            if (resource.isEmpty()) throw new IllegalArgumentException("Empty item resource");
            merge(merged, resource, amount);
        } catch (RuntimeException cause) {
            throw new IllegalArgumentException("Cannot import chest item " + key, cause);
        }
    }

    private static CompoundTag identityMap(CompoundTag data, String name, CompoundTag items) {
        if (!data.contains(name)) return new CompoundTag();
        CompoundTag map = data.getCompound(name).orElseThrow(() -> new IllegalArgumentException("Invalid " + name));
        for (String key : map.keySet()) {
            if (!items.contains(key) || !(map.get(key) instanceof CompoundTag)) {
                throw new IllegalArgumentException("Unmatched or invalid " + name + " entry " + key);
            }
        }
        return map;
    }

    private ItemStack readStack(String key, CompoundTag tags, CompoundTag snapshots, boolean componentFormat) {
        int separator = key.indexOf('#');
        Identifier id = Identifier.parse(separator < 0 ? key : key.substring(0, separator));
        if (snapshots.get(key) instanceof CompoundTag snapshot) {
            ItemStack stack = ItemStack.CODEC.parse(ops, snapshot).getOrThrow();
            if (tags.contains(key) || snapshot.contains("tag") || stack.getCount() != 1
                    || stack.getComponentsPatch().isEmpty() || !id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
                throw new IllegalArgumentException("Mismatched component snapshot");
            }
            return stack;
        }
        CompoundTag tag = tags.getCompoundOrEmpty(key);
        if (separator >= 0 && (!tags.contains(key) || (!componentFormat && tag.isEmpty()))) {
            throw new IllegalArgumentException("Missing identity data for hashed item");
        }
        // The component-map writer uses nbtData for older CUSTOM_DATA-only variants.
        if (componentFormat) {
            var item = BuiltInRegistries.ITEM.getValue(id);
            if (item == null || item == Items.AIR) throw new IllegalArgumentException("Unavailable item " + id);
            var stack = new ItemStack(item);
            if (tags.contains(key)) stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag.copy()));
            return stack;
        }
        // Run the data fixer before the registry lookup so old vanilla names can be renamed.
        return ItemStack.CODEC.parse(ops, upgradeLegacyStackTag(id, tag)).getOrThrow();
    }

    static long positiveLong(Tag tag, String key) {
        if (!(tag instanceof LongTag count) || count.longValue() <= 0) {
            throw new IllegalArgumentException("Expected a positive long for " + key);
        }
        return count.longValue();
    }

    static <K> void merge(Map<K, Long> amounts, K key, long amount) {
        if (amounts.size() >= ChestHandler.MAX_VARIANTS && !amounts.containsKey(key)) {
            throw new IllegalArgumentException("Too many distinct chest variants");
        }
        amounts.merge(key, amount, Math::addExact);
    }

    private static CompoundTag upgradeLegacyStackTag(Identifier itemId, CompoundTag legacyData) {
        CompoundTag legacyStack = new CompoundTag();
        legacyStack.putString("id", itemId.toString());
        legacyStack.putByte("Count", (byte) 1);
        if (!legacyData.isEmpty()) legacyStack.put("tag", legacyData.copy());
        return upgrade(legacyStack, MINECRAFT_1_20_1_DATA_VERSION);
    }

    static CompoundTag itemSuperStack(CompoundTag row) {
        if (row.contains("components") && !(row.get("components") instanceof CompoundTag)) {
            throw new IllegalArgumentException("Invalid legacy item components");
        }
        CompoundTag stack = row.copy();
        stack.remove("realCount");
        stack.putInt("count", 1);
        return stack;
    }

    private static CompoundTag upgrade(CompoundTag stack, int version) {
        Dynamic<Tag> upgraded = DataFixers.getDataFixer().update(
                References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, stack),
                version, SharedConstants.getCurrentVersion().dataVersion().version());
        if (upgraded.getValue() instanceof CompoundTag compoundTag) return compoundTag;
        throw new IllegalStateException("Legacy item stack data fixer returned a non-compound tag");
    }
}
