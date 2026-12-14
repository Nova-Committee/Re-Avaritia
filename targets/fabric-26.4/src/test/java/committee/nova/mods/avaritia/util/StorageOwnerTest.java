package committee.nova.mods.avaritia.util;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageOwnerTest {
    @Test
    void acceptsEveryVersionAndVariantWrittenByUuid() {
        for (long version = 0; version < 16; version++) {
            for (long variant = 0; variant < 16; variant++) {
                String name = new UUID(version << 12, (variant << 60) | 0xabcdL).toString();
                assertTrue(name.matches(StorageUtils.OWNER_DIRECTORY_REGEX), name);
            }
        }
    }

    @Test
    void rejectsAliasesOfTheSameOwner() {
        String name = "00000000-0000-0000-0009-01ab23456789";
        assertFalse(name.matches(StorageUtils.UUID_REGEX));
        for (String invalid : new String[]{"0-0-0-9-01ab23456789", name.toUpperCase(), name + " ", name + "\n",
                name.replace('-', '_'), name.substring(1), name + "0", name.replace('9', '９')}) {
            assertFalse(invalid.matches(StorageUtils.OWNER_DIRECTORY_REGEX), invalid);
        }
    }

    @Test
    void acceptsOldEmptyStorageButRejectsLossyDecoding() {
        CompoundTag source = new CompoundTag();
        CompoundTag decoded = new CompoundTag();
        decoded.put("items", new CompoundTag());
        decoded.put("components", new CompoundTag());
        assertFalse(StorageUtils.preservesStorage(source, decoded));
        source.put("items", new CompoundTag());
        assertTrue(StorageUtils.preservesStorage(source, decoded));
        source.putString("items", "wrong type");
        assertFalse(StorageUtils.preservesStorage(source, decoded));
        CompoundTag unknown = new CompoundTag();
        unknown.putLong("missing:item", 53L);
        source.put("items", unknown);
        assertFalse(StorageUtils.preservesStorage(source, decoded));
        decoded.put("items", unknown.copy());
        source.putString("generation", "");
        assertTrue(StorageUtils.preservesStorage(source, decoded));
        source.putLong("generation", 0L);
        assertFalse(StorageUtils.preservesStorage(source, decoded));
        source.putString("generation", "previous");
        assertFalse(StorageUtils.preservesStorage(source, decoded));
    }
}
