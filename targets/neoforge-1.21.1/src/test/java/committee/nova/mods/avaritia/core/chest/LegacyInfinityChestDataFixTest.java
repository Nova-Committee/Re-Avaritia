package committee.nova.mods.avaritia.core.chest;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyInfinityChestDataFixTest {

    @BeforeAll
    static void detectGameVersion() {
        SharedConstants.tryDetectVersion();
    }

    @Test
    void upgradesLegacyVanillaTagsToDataComponents() {
        CompoundTag legacy = new CompoundTag();
        legacy.putInt("Damage", 7);
        legacy.putInt("RepairCost", 3);
        legacy.putString("legacy_custom", "preserved");
        CompoundTag display = new CompoundTag();
        display.putString("Name", "{\"text\":\"Legacy\"}");
        legacy.put("display", display);

        CompoundTag upgraded = ServerChestHandler.upgradeLegacyStackTag(
                ResourceLocation.withDefaultNamespace("diamond_sword"), legacy);
        CompoundTag components = upgraded.getCompound("components");

        assertEquals("minecraft:diamond_sword", upgraded.getString("id"));
        assertEquals(1, upgraded.getInt("count"));
        assertEquals(7, components.getInt("minecraft:damage"));
        assertEquals(3, components.getInt("minecraft:repair_cost"));
        assertTrue(components.contains("minecraft:custom_name"));
        assertEquals("preserved",
                components.getCompound("minecraft:custom_data").getString("legacy_custom"));
    }

    @Test
    void reportsUnavailableLegacyItemsAsIncomplete() {
        CompoundTag data = new CompoundTag();
        CompoundTag items = new CompoundTag();
        items.putLong("missing_mod:removed_item", 42L);
        data.put("items", items);

        assertRejected(data);
    }

    @Test
    void sumsOnlyMatchingUpgradedComponentsWithoutLosingLongPrecision() {
        var handler = new ServerChestHandler();
        var data = legacy(4_294_967_313L, 281_474_976_710_679L, "Blue");
        var original = data.copy();
        handler.initialize(data);
        handler.requireCompleteLoad();
        assertEquals(original, data);
        assertEquals(1, handler.storageItems.size());
        assertTrue(handler.storageItems.containsValue(281_479_271_677_992L));

        handler.initialize(legacy(7, 11, "Other"));
        handler.requireCompleteLoad();
        assertEquals(2, handler.storageItems.size());
        assertTrue(handler.storageItems.containsValue(7L));
        assertTrue(handler.storageItems.containsValue(11L));
    }

    @Test
    void checksSumPerIdentityAndRejectsIncompleteLegacyTags() {
        var handler = new ServerChestHandler();
        handler.initialize(legacy(Long.MAX_VALUE - 7, 7, "Blue"));
        handler.requireCompleteLoad();
        assertTrue(handler.storageItems.containsValue(Long.MAX_VALUE));
        assertRejected(legacy(7, Long.MAX_VALUE - 6, "Blue"));
        var data = legacy(7, 11, "Blue");
        data.getCompound("nbtData").remove("minecraft:diamond#one");
        assertRejected(data);
        data.putString("nbtData", "broken");
        assertRejected(data);
        data.remove("nbtData");
        assertRejected(data);
    }

    @Test
    void validatesRawListsBeforeCoercionAndCombinesExactDuplicates() {
        var data = new CompoundTag();
        assertRejected(data);
        data.putString("items", "broken");
        assertRejected(data);
        var items = new ListTag();
        data.put("items", items);
        items.add(StringTag.valueOf("invalid"));
        assertRejected(data);
        items.clear();
        var entry = new CompoundTag();
        entry.putString("id", "minecraft:diamond");
        entry.putLong("realCount", 7);
        items.add(entry.copy());
        items.add(entry);
        entry.putLong("realCount", 11);
        var handler = new ServerChestHandler();
        handler.initialize(data);
        handler.requireCompleteLoad();
        assertTrue(handler.storageItems.containsValue(18L));
        entry.putLong("realCount", Long.MAX_VALUE);
        assertRejected(data);
        entry.putDouble("realCount", 4.5);
        assertRejected(data);
        entry.putLong("realCount", 11);
        entry.put("tag", new CompoundTag());
        assertRejected(data);
        entry.remove("tag");
        data.put("components", new CompoundTag());
        assertRejected(data);
    }

    private static void assertRejected(CompoundTag data) {
        var handler = new ServerChestHandler();
        handler.initialize(data);
        assertFalse(handler.isLoadComplete());
        assertTrue(handler.storageItems.isEmpty());
        assertThrows(RuntimeException.class, handler::requireCompleteLoad);
    }

    private static CompoundTag legacy(long a, long b, String secondLabel) {
        var data = new CompoundTag();
        var items = new CompoundTag();
        var tags = new CompoundTag();
        items.putLong("minecraft:diamond#one", a);
        items.putLong("minecraft:diamond#two", b);
        tags.put("minecraft:diamond#one", legacyTag("\"Blue\"", "Blue"));
        tags.put("minecraft:diamond#two", legacyTag("{\"text\":\"Blue\"}", secondLabel));
        data.put("items", items);
        data.put("nbtData", tags);
        return data;
    }

    private static CompoundTag legacyTag(String name, String label) {
        var tag = new CompoundTag();
        var display = new CompoundTag();
        display.putString("Name", name);
        tag.put("display", display);
        tag.putString("qa", label);
        return tag;
    }
}
