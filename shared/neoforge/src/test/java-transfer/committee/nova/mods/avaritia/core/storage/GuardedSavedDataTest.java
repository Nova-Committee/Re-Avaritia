package committee.nova.mods.avaritia.core.storage;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GuardedSavedDataTest {
    private static final class Storage extends GuardedSavedData {
        Storage(Path path) { super(path); }
    }

    @Test
    void vanillaFactoryDirtiesOnlyGenuinelyNewFiles(@TempDir Path dir) throws IOException {
        Path path = dir.resolve("test.dat");
        var fresh = new Storage(path);
        fresh.setDirty();
        assertTrue(fresh.isDirty());
        Files.createFile(path);
        var failed = new Storage(path);
        failed.setDirty();
        failed.setDirty(true);
        assertTrue(failed.isUnavailable());
        assertFalse(failed.isDirty());
        var codec = GuardedSavedData.guarded(Codec.BOOL.xmap(flag -> failed, Storage::isUnavailable), root -> {});
        assertFalse(codec.encodeStart(NbtOps.INSTANCE, failed).isSuccess());
    }

    @Test
    void vanillaCannotRecoverPartialInventory() {
        var list = new ListTag();
        list.add(StringTag.valueOf("invalid"));
        var ordinary = Codec.INT.listOf();
        var partial = ordinary.parse(NbtOps.INSTANCE, list);
        assertTrue(partial.resultOrPartial().isPresent());
        var checked = GuardedSavedData.complete(ordinary, root -> {});
        var refused = checked.parse(NbtOps.INSTANCE, list);
        assertTrue(refused.resultOrPartial().isEmpty());
        assertEquals(partial.error().orElseThrow().message(), refused.error().orElseThrow().message());
    }

    @Test
    void omittedDefaultsRemainValidAndNarrowingIsRejected() {
        var root = new CompoundTag();
        StoredInventory.channels(root, entry -> fail());
        root.put("channels", new ListTag());
        root.putBoolean("legacy_imported", true);
        StoredInventory.channels(root, entry -> fail());
        root.putDouble("legacy_imported", 1.5);
        assertThrows(IllegalArgumentException.class, () -> StoredInventory.channels(root, entry -> fail()));
        root.putLong("id", 1L << 32);
        assertThrows(IllegalArgumentException.class, () -> StoredInventory.integer(root.get("id"), "id", 0, 9999));
        root.putLong("energy", -1);
        assertThrows(IllegalArgumentException.class, () -> StoredInventory.integer(root.get("energy"), "energy", 0, Long.MAX_VALUE));
    }

    @Test
    void repeatsAreMergedByIdentityOnlyWhenTheTotalFits() {
        record Entry(String key, long amount) {}
        var full = new Entry("a", Long.MAX_VALUE);
        var one = new Entry("b", 1);
        assertEquals(2, StoredInventory.variants(List.of(one, full, one), Entry::key, Entry::amount));
        assertThrows(ArithmeticException.class,
                () -> StoredInventory.variants(List.of(full, one, full), Entry::key, Entry::amount));
    }
}
