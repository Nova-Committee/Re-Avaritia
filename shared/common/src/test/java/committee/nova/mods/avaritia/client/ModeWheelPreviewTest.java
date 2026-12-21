package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ModeWheelPreviewTest {
    @Test
    void onlyGroupsWithModelPredicatesChangeFlags() {
        var visual = Set.of("infinity_shield/mode", "infinity_umbrella/mode", "infinity_bow/mode",
                "infinity_sword/mode", "infinity_shovel/mode", "infinity_clock/clock",
                "infinity_pickaxe/mining", "infinity_spear/mode");
        int sectors = 0;
        for (var item : ModeWheelCatalog.items().values()) {
            for (var group : item.groups()) {
                String key = item.itemId() + "/" + group.id();
                assertEquals(visual.contains(key), ModeWheelPreview.changesModel(item.itemId(), group.id()), key);
                sectors += group.modes().size();
            }
        }
        assertEquals(60, sectors);
    }

    @Test
    void switchingEachPreviewClearsOnlyItsOwnGroupIncludingLungeForRangedSpear() {
        for (var item : ModeWheelCatalog.items().values()) {
            for (var group : item.groups()) {
                if (!ModeWheelPreview.changesModel(item.itemId(), group.id())) continue;
                var stored = new CompoundTag();
                stored.putString("unrelated", "keep");
                for (String key : item.modes()) stored.putBoolean(key, true);
                var before = stored.copy();
                for (String target : group.modes()) {
                    var copy = stored.copy();
                    ModeWheelPreview.select(copy, group, target);
                    var expected = before.copy();
                    for (String other : group.modes()) if (!other.equals(target)) expected.putBoolean(other, false);
                    assertEquals(expected, copy, target);
                    assertEquals(before, stored, target);
                }
            }
        }
    }
}
