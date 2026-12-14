package committee.nova.mods.avaritia.core.chest;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChestSnapshotTest {
    private static final String KEY = "minecraft:diamond#acd810c37464096c";

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void plainLegacyEntryNeedsNoSnapshot() {
        var data = chest("minecraft:diamond");
        var handler = new ServerChestHandler(data);
        assertEquals(5L, handler.getRealItemAmount("minecraft:diamond"));
        assertEquals(data.get("items"), handler.buildData().get("items"));
    }

    @Test
    void rejectsMissingVariantOrMalformedMap() {
        var data = chest(KEY);
        rejects(data, KEY);
        data.putString("components", "invalid");
        rejects(data, "components");
        var entries = new CompoundTag();
        entries.putString(KEY, "invalid");
        data.put("components", entries);
        rejects(data, KEY);
        entries.put(KEY, new CompoundTag());
        rejects(data, KEY);
    }

    @Test
    void invalidSnapshotCannotFallBackToLegacyData() {
        var data = chest(KEY);
        var entries = new CompoundTag();
        entries.put(KEY, new CompoundTag());
        data.put("nbtData", entries);
        data.put("components", entries.copy());
        rejects(data, KEY);
    }

    @Test
    void reportsUnknownAndMistypedComponents() {
        var data = chest(KEY);
        var patch = new CompoundTag();
        var snapshot = new CompoundTag();
        snapshot.putString("id", "minecraft:diamond");
        snapshot.putInt("count", 1);
        snapshot.put("components", patch);
        var entries = new CompoundTag();
        entries.put(KEY, snapshot);
        data.put("components", entries);
        patch.putString("gone:mark", "Blue");
        rejects(data, "gone:mark");
        patch.remove("gone:mark");
        patch.putInt("minecraft:custom_name", 42);
        rejects(data, KEY);
    }

    private static CompoundTag chest(String key) {
        var data = new CompoundTag();
        var items = new CompoundTag();
        items.putLong(key, 5L);
        data.put("items", items);
        return data;
    }

    private static void rejects(CompoundTag data, String detail) {
        var original = data.copy();
        var failure = assertThrows(IllegalArgumentException.class, () -> new ServerChestHandler(data));
        assertTrue(failure.getMessage().contains(detail), failure::getMessage);
        assertEquals(original, data);
    }
}
