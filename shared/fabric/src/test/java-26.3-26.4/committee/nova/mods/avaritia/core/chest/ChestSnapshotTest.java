package committee.nova.mods.avaritia.core.chest;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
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

    @Test
    void clientRebuildsWhenTheVariantChangesAtTheSameCount() {
        class Updates extends InfinityChestContainer {
            int pages;
            int counts;

            Updates() {
                super(null);
            }

            @Override
            public void refreshContainer(boolean full) {
                if (full) pages++;
                else counts++;
            }
        }
        var updates = new Updates();
        // Bootstrap alone does not bind item components. Observe invalidation without decoding.
        var client = new ClientChestHandler() {
            @Override
            protected ItemStack buildStack(String id) {
                return ItemStack.EMPTY;
            }
        };
        client.fullUpdate(named("Blue"));
        client.addListener(updates);
        client.update(named("Blue"));
        assertEquals(0, updates.pages + updates.counts);
        client.update(named("Gold"));
        assertEquals(1, updates.pages);
        assertEquals(named("Gold").getCompoundOrEmpty("components").get(KEY), client.componentDataCache.get(KEY));
        var delta = named("Gold");
        delta.getCompoundOrEmpty("items").putLong(KEY, 19L);
        client.update(delta);
        assertEquals(1, updates.pages);
        assertEquals(1, updates.counts);
        assertEquals(19L, client.getRealItemAmount(KEY));

        var legacy = chest(KEY);
        var tags = new CompoundTag();
        tags.put(KEY, new CompoundTag());
        legacy.put("nbtData", tags);
        client.update(legacy);
        assertEquals(2, updates.pages);
        assertEquals(tags.get(KEY), client.nbtDataCache.get(KEY));
        assertTrue(client.componentDataCache.isEmpty());
        client.update(named("Blue"));
        assertTrue(client.nbtDataCache.isEmpty());
        var empty = chest(KEY);
        empty.getCompoundOrEmpty("items").putLong(KEY, 0L);
        client.update(empty);
        assertEquals(4, updates.pages);
        assertTrue(client.isEmpty() && client.componentDataCache.isEmpty());
        client.update(named("Blue"));
        updates.viewingObject.add(KEY);
        var next = new Updates();
        client.addListener(next);
        assertTrue(updates.viewingObject.isEmpty());
        assertEquals(5L, client.getRealItemAmount(KEY));
        next.viewingObject.add(KEY);
        client.removeListener();
        assertTrue(next.viewingObject.isEmpty());
        client.update(named("Gold"));
        assertTrue(client.isEmpty() && client.componentDataCache.isEmpty());
    }

    private static CompoundTag named(String name) {
        var patch = new CompoundTag();
        patch.putString("minecraft:custom_name", name);
        var snapshot = new CompoundTag();
        snapshot.putString("id", "minecraft:diamond");
        snapshot.putInt("count", 1);
        snapshot.put("components", patch);
        var entries = new CompoundTag();
        entries.put(KEY, snapshot);
        var data = chest(KEY);
        data.put("components", entries);
        return data;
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
