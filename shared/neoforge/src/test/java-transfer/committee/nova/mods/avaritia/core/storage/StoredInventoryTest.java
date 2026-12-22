package committee.nova.mods.avaritia.core.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class StoredInventoryTest {
    @Test
    void chestAddressesCannotBeDiscardedOrCoerced() {
        var chest = new CompoundTag();
        chest.putIntArray("channel", new int[]{0, 1, 0, 2});
        StoredInventory.uuid(chest, "channel");
        assertThrows(IllegalArgumentException.class, () -> StoredInventory.uuid(chest, "owner"));
        chest.putString("owner", "unknown");
        assertThrows(IllegalArgumentException.class, () -> StoredInventory.uuid(chest, "owner"));
        chest.put("contents", new ListTag());
        assertThrows(IllegalArgumentException.class,
                () -> StoredInventory.fields(chest, Set.of("owner", "channel", "items")));
    }

    @Test
    void noTruncationOrIgnoredPayloadOnResourceRows() {
        var chest = new CompoundTag();
        StoredInventory.resources(chest, "items");
        var list = new ListTag();
        var item = new CompoundTag();
        var resource = new CompoundTag();
        resource.putString("id", "minecraft:diamond");
        item.put("resource", resource);
        list.add(item);
        chest.put("items", list);
        item.putDouble("amount", 1.75);
        assertThrows(IllegalArgumentException.class, () -> StoredInventory.resources(chest, "items"));
        item.putLong("amount", Long.MAX_VALUE);
        StoredInventory.resources(chest, "items");
        resource.put("unknown_patch", new CompoundTag());
        assertThrows(IllegalArgumentException.class, () -> StoredInventory.resources(chest, "items"));
    }
}
