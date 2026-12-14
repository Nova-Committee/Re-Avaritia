package committee.nova.mods.avaritia.core.channel;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LegacyChannelReaderTest {
    @Test
    void energyKeysAndLongsRoundTripWithoutUsingTheResourceRegistry() {
        var root = new CompoundTag();
        var values = new CompoundTag();
        Map<String, Long> expected = Map.of("legacy.RF", Long.MAX_VALUE, "test:eu", 9007199254740993L,
                "avaritia:forge_energy", 42L, "minecraft:diamond", 3L, "opaque key", 7L);
        expected.forEach(values::putLong);
        root.put("energies", values);
        var amounts = LegacyChannelReader.amounts(root, "energies");
        assertEquals(expected, amounts);
        amounts.clear();
        assertEquals(expected, LegacyChannelReader.amounts(root, "energies"));
    }

    @Test
    void emptyAndMissingMapsAreValidButWrongTypesAreNot() {
        for (String key : new String[]{"items", "fluids", "energies"}) {
            var root = new CompoundTag();
            assertTrue(LegacyChannelReader.amounts(root, key).isEmpty());
            root.put(key, new CompoundTag());
            assertTrue(LegacyChannelReader.amounts(root, key).isEmpty());
            root.putString(key, "bad");
            assertThrows(IllegalArgumentException.class, () -> LegacyChannelReader.amounts(root, key));
        }
    }

    @Test
    void malformedQuantityCannotBeMistakenForAnEmptyChannel() {
        var root = new CompoundTag();
        var values = new CompoundTag();
        root.put("items", values);
        values.putLong("minecraft:emerald", 23L);
        for (long n : new long[]{0, -1, Long.MIN_VALUE}) {
            values.putLong("minecraft:diamond", n);
            assertThrows(IllegalArgumentException.class, () -> LegacyChannelReader.amounts(root, "items"));
        }
        values.putInt("minecraft:diamond", 1);
        assertThrows(IllegalArgumentException.class, () -> LegacyChannelReader.amounts(root, "items"));
        values.putDouble("minecraft:diamond", 1.5);
        assertThrows(IllegalArgumentException.class, () -> LegacyChannelReader.amounts(root, "items"));
    }
}
