package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModeWheelSavedStateTest {
    private static List<String> checked(String id, CompoundTag root, boolean silk) {
        var item = ModeWheelCatalog.item(id).orElseThrow();
        var before = root == null ? null : root.copy();
        boolean[] active = ModeWheelSavedState.resolve(item, root, silk);
        assertEquals(before, root, "Reading a HUD preview must not initialize or change item data");
        var modes = item.modes();
        assertEquals(modes.size(), active.length);
        var checked = new ArrayList<String>();
        for (int i = 0; i < active.length; i++) if (active[i]) checked.add(modes.get(i));
        return checked;
    }

    private static CompoundTag flags(String... enabled) {
        var root = new CompoundTag();
        var mode = new CompoundTag();
        for (String key : enabled) mode.putBoolean(key, true);
        root.put("mode", mode);
        return root;
    }

    @Test
    void missingAndClearedDataShowTheEffectiveDefaultInEveryGroup() {
        for (var item : ModeWheelCatalog.items().values()) {
            var expected = item.groups().stream().map(group -> group.modes().get(0)).toList();
            assertEquals(expected, checked(item.itemId(), null, false), item.itemId());
            assertEquals(expected, checked(item.itemId(), new CompoundTag(), false), item.itemId());
            var cleared = new CompoundTag();
            var mode = new CompoundTag();
            for (String key : item.modes()) mode.putBoolean(key, false);
            cleared.put("mode", mode);
            assertEquals(expected, checked(item.itemId(), cleared, false), item.itemId());
        }
    }

    @Test
    void clockReadsRootSpeedIndependentlyOfItsUpFlagAndIgnoresSyntheticBooleans() {
        for (int speed : new int[]{64, 1, 4, 16, 256, 512}) {
            String saved = "infinity_clock_" + speed + "x";
            var up = flags("infinity_clock_up", "infinity_clock_16x");
            up.putInt("SpeedMultiplier", speed);
            var normal = flags("infinity_clock_512x");
            normal.putInt("SpeedMultiplier", speed);
            assertEquals(List.of("infinity_clock_up", saved), checked("infinity_clock", up, false));
            assertEquals(List.of("infinity_clock_normal", saved), checked("infinity_clock", normal, false));
        }
        var custom = flags("infinity_clock_up");
        custom.putInt("SpeedMultiplier", 7);
        assertEquals(List.of("infinity_clock_up"), checked("infinity_clock", custom, false));
    }

    @Test
    void collectionUsesSilkInsteadOfFakeModeFlagsAndPreservesTheMiningGroup() {
        var hammer = flags("infinity_pickaxe_hammer", "infinity_pickaxe_fortune", "infinity_pickaxe_silk_touch");
        assertEquals(List.of("infinity_pickaxe_hammer", "infinity_pickaxe_fortune"), checked("infinity_pickaxe", hammer, false));
        assertEquals(List.of("infinity_pickaxe_hammer", "infinity_pickaxe_silk_touch"), checked("infinity_pickaxe", hammer, true));
        assertEquals(List.of("infinity_pickaxe_normal", "infinity_pickaxe_silk_touch"), checked("infinity_pickaxe", null, true));
        assertEquals(List.of("crystal_pickaxe_silk_touch"), checked("crystal_pickaxe", null, true));
        assertEquals(List.of("crystal_pickaxe_fortune"), checked("crystal_pickaxe", flags("crystal_pickaxe_silk_touch"), false));
    }

    @Test
    void returningToTheSameItemInTheOtherHandRecomputesBothGroups() {
        var left = flags("infinity_clock_up");
        left.putInt("SpeedMultiplier", 64);
        var right = new CompoundTag();
        assertEquals(List.of("infinity_clock_up", "infinity_clock_64x"), checked("infinity_clock", left, false));
        assertEquals(List.of("infinity_clock_normal", "infinity_clock_1x"), checked("infinity_clock", right, false));
        assertEquals(List.of("infinity_clock_up", "infinity_clock_64x"), checked("infinity_clock", left, false));
        left.putInt("SpeedMultiplier", 1);
        assertEquals(List.of("infinity_clock_up", "infinity_clock_1x"), checked("infinity_clock", left, false));
    }

    @Test
    void listModesRespectFirstTrueOrderAndSingleFeatureModesRespectTheirActualFlag() {
        assertEquals(List.of("infinity_trident_loyalty"), checked("infinity_trident", null, false));
        assertEquals(List.of("infinity_shield_defending"), checked("infinity_shield",
                flags("infinity_shield_defending", "infinity_shield_float"), false));
        assertEquals(List.of("infinity_umbrella_rain"), checked("infinity_umbrella", flags("infinity_umbrella_rain"), false));
        assertEquals(List.of("infinity_bow_tracer"), checked("infinity_bow",
                flags("infinity_bow_normal", "infinity_bow_tracer"), false));
    }
}
