package committee.nova.mods.avaritia.core.chest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.LongTag;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LegacyChestReaderTest {
    @Test
    void itemSuperSeparatesStackForDataFixerFromStoredQuantity() {
        var row = new CompoundTag();
        row.putString("id", "minecraft:diamond");
        row.putLong("realCount", Long.MAX_VALUE);
        var patch = new CompoundTag();
        patch.putString("minecraft:custom_name", "\"Blue\"");
        row.put("components", patch);
        var stack = LegacyChestReader.itemSuperStack(row);
        assertEquals(1, stack.getIntOr("count", 0));
        assertEquals(patch, stack.getCompoundOrEmpty("components"));
        assertFalse(stack.contains("realCount"));
        stack.getCompoundOrEmpty("components").remove("minecraft:custom_name");
        assertEquals(Long.MAX_VALUE, row.getLongOr("realCount", 0));
        assertEquals("\"Blue\"", patch.getStringOr("minecraft:custom_name", ""));
    }

    @Test
    void quantitiesMustBePositiveLongs() {
        assertEquals(Long.MAX_VALUE, LegacyChestReader.positiveLong(LongTag.valueOf(Long.MAX_VALUE), "a"));
        assertThrows(IllegalArgumentException.class, () -> LegacyChestReader.positiveLong(null, "a"));
        assertThrows(IllegalArgumentException.class, () -> LegacyChestReader.positiveLong(IntTag.valueOf(7), "a"));
        assertThrows(IllegalArgumentException.class, () -> LegacyChestReader.positiveLong(LongTag.valueOf(0), "a"));
        assertThrows(IllegalArgumentException.class, () -> LegacyChestReader.positiveLong(LongTag.valueOf(-1), "a"));
    }

    @Test
    void identityMergesAreExactAndPreserveFirstAppearance() {
        var amounts = new LinkedHashMap<String, Long>();
        LegacyChestReader.merge(amounts, "first", 7);
        LegacyChestReader.merge(amounts, "second", 11);
        LegacyChestReader.merge(amounts, "first", Long.MAX_VALUE - 7);
        assertThrows(ArithmeticException.class, () -> LegacyChestReader.merge(amounts, "first", 1));
        assertEquals(List.of("first", "second"), List.copyOf(amounts.keySet()));
        assertEquals(Long.MAX_VALUE, amounts.get("first"));
        assertEquals(11L, amounts.get("second"));
    }

    @Test
    void lastVariantCanMergeButNoNewVariantFits() {
        var amounts = new LinkedHashMap<Integer, Long>();
        for (int i = 0; i < ChestHandler.MAX_VARIANTS; i++) LegacyChestReader.merge(amounts, i, 1);
        LegacyChestReader.merge(amounts, 0, 1);
        assertEquals(2L, amounts.get(0));
        assertThrows(IllegalArgumentException.class,
                () -> LegacyChestReader.merge(amounts, ChestHandler.MAX_VARIANTS, 1));
        assertEquals(ChestHandler.MAX_VARIANTS, amounts.size());
    }
}
