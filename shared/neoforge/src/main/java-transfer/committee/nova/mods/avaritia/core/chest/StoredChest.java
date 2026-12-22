package committee.nova.mods.avaritia.core.chest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import committee.nova.mods.avaritia.core.storage.StoredInventory;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** A single persistent address and its ordered contents, before live handler limits apply. */
record StoredChest(UUID owner, UUID channel, List<ChestHandler.StoredItem> items) {
    static final Codec<StoredChest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(StoredChest::owner),
            UUIDUtil.CODEC.fieldOf("channel").forGetter(StoredChest::channel),
            ChestHandler.STORED_ITEM_CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(StoredChest::items)
    ).apply(instance, StoredChest::new));

    StoredChest {
        items = List.copyOf(items);
    }

    static void checkTag(CompoundTag entry) {
        StoredInventory.fields(entry, Set.of("owner", "channel", "items"));
        StoredInventory.uuid(entry, "owner");
        StoredInventory.uuid(entry, "channel");
        StoredInventory.resources(entry, "items");
    }

    void checkCapacity() {
        int count = StoredInventory.variants(items, ChestHandler.StoredItem::resource, ChestHandler.StoredItem::amount);
        if (count > ChestHandler.MAX_VARIANTS) {
            throw new IllegalArgumentException("Too many variants in infinity chest " + owner + "/" + channel);
        }
    }
}
