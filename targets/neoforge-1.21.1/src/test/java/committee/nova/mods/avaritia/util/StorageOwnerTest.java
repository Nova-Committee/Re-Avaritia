package committee.nova.mods.avaritia.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageOwnerTest {
    @Test
    void protectsNewlyRecognizedOwnersDuringChestUpgrade() {
        assertTrue("00000000-0000-0000-0009-01ab23456789".matches(StorageUtils.OWNER_DIRECTORY_REGEX));
        assertFalse("0-0-0-9-01ab23456789".matches(StorageUtils.OWNER_DIRECTORY_REGEX));
        CompoundTag source = new CompoundTag();
        assertFalse(StorageUtils.preservesChestEntries(source, 0));
        source.putString("items", "wrong type");
        assertFalse(StorageUtils.preservesChestEntries(source, 0));
        CompoundTag items = new CompoundTag();
        source.put("items", items);
        assertTrue(StorageUtils.preservesChestEntries(source, 0));
        items.putLong("minecraft:emerald", 26);
        items.putLong("minecraft:diamond", 7);
        assertTrue(StorageUtils.preservesChestEntries(source, 2));
        assertFalse(StorageUtils.preservesChestEntries(source, 1));
        source.putString("nbtData", "wrong type");
        assertFalse(StorageUtils.preservesChestEntries(source, 2));
    }

    @Test
    void validatesOriginalListSizeBeforeTypeCoercion() {
        CompoundTag source = new CompoundTag();
        ListTag items = new ListTag();
        source.put("items", items);
        assertTrue(StorageUtils.preservesChestEntries(source, 0));
        CompoundTag item = new CompoundTag();
        items.add(item);
        assertFalse(StorageUtils.preservesChestEntries(source, 0));
        item.putDouble("realCount", 4.5);
        assertFalse(StorageUtils.preservesChestEntries(source, 1));
        item.putLong("realCount", 7);
        assertTrue(StorageUtils.preservesChestEntries(source, 1));
        source.put("components", new CompoundTag());
        assertFalse(StorageUtils.preservesChestEntries(source, 1));
    }
}
