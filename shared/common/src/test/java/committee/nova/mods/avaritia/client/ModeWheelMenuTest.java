package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import committee.nova.mods.avaritia.common.mode.ModeWheelInteraction;
import committee.nova.mods.avaritia.common.mode.ModeWheelMath;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static committee.nova.mods.avaritia.client.ModeWheelMenu.Action.*;
import static org.junit.jupiter.api.Assertions.*;

class ModeWheelMenuTest {
    private static ModeWheelMenu open(String id) {
        return new ModeWheelMenu(ModeWheelCatalog.item(id).orElseThrow());
    }

    private static void point(ModeWheelMenu menu, int i) {
        var layout = ModeWheelMath.layout(427, 240, menu.size());
        double angle = ModeWheelMath.sectorCenterAngle(i, menu.size());
        double r = i < 0 ? 0 : layout.nodeRadius();
        menu.point(layout.centerX() + r * Math.cos(angle), layout.centerY() + r * Math.sin(angle), layout);
    }

    private static ModeWheelMenu.Action click(ModeWheelMenu menu, int i) {
        point(menu, i);
        menu.press();
        return menu.activate(true);
    }

    @Test
    void allAndOnlyRealCatalogueModesAreReachable() {
        for (var spec : ModeWheelCatalog.items().values()) {
            var menu = open(spec.itemId());
            var modes = new ArrayList<String>();
            for (int i = 0; i < menu.size(); i++) {
                var entry = menu.entry(i);
                if (entry.submenu()) {
                    assertEquals(PAGE, click(menu, i));
                    assertTrue(menu.nested());
                    for (int j = 0; j < menu.size(); j++) {
                        var choice = menu.entry(j);
                        assertFalse(choice.submenu());
                        assertTrue(spec.contains(choice.group(), choice.mode()));
                        modes.add(choice.mode());
                    }
                    assertEquals(PAGE, click(menu, -1));
                } else {
                    assertTrue(spec.contains(entry.group(), entry.mode()));
                    modes.add(entry.mode());
                }
                assertFalse(menu.nested());
            }
            assertEquals(spec.modes(), modes);
            assertEquals(CANCEL, click(menu, -1));
        }
    }

    @Test
    void clockHasTwoDirectModesAndOneRateMenuWithTheSavedMultiplier() {
        var menu = open("infinity_clock");
        boolean[] saved = {true, false, false, false, false, true, false, false};
        assertEquals(3, menu.size());
        assertEquals("infinity_clock_normal", menu.entry(0).mode());
        assertEquals("infinity_clock_up", menu.entry(1).mode());
        assertEquals("infinity_clock_64x", menu.entry(2).current(saved));
        assertArrayEquals(new boolean[]{true, false, false}, menu.active(saved));
        point(menu, 2);
        assertEquals(PAGE, menu.activate(false));
        assertEquals(6, menu.size());
        assertArrayEquals(new boolean[]{false, false, false, true, false, false}, menu.active(saved));
        assertEquals(SELECT, click(menu, 0));
        assertEquals("infinity_clock_1x", menu.entry(menu.selected()).mode());
        assertEquals(NONE, menu.activate(true));
    }

    @Test
    void jumpingStraightFrom64xToTheWindowCenterCannotCommitTheOldHover() {
        for (int scale : new int[]{1, 2}) {
            for (boolean byClick : new boolean[]{true, false}) {
                var menu = open("infinity_clock");
                assertEquals(PAGE, click(menu, 2));
                var layout = ModeWheelMath.layout(854 / scale, 480 / scale, menu.size());
                assertEquals(3, menu.point(381.0 / scale, 320.0 / scale, layout));
                assertEquals("infinity_clock_64x", menu.entry(menu.selected()).mode());
                if (byClick) menu.press();
                assertEquals(-1, menu.point(427.0 / scale, 240.0 / scale, layout));
                assertEquals(byClick ? PAGE : CANCEL, menu.activate(byClick));
                if (byClick) {
                    assertFalse(menu.nested());
                    point(menu, 1);
                    assertEquals(NONE, menu.activate(false));
                }
            }
        }
    }

    @Test
    void noOldHoverOrKeyReleaseCanCommitAfterNavigation() {
        var menu = open("infinity_pickaxe");
        assertEquals(PAGE, click(menu, 1));
        point(menu, 1);
        assertEquals(-1, menu.selected());
        assertEquals(NONE, menu.activate(false));
        assertEquals(PAGE, click(menu, -1));
        assertFalse(menu.nested());
        point(menu, 0);
        assertEquals(NONE, menu.activate(false));
        assertFalse(menu.nested());
        assertEquals(PAGE, click(menu, 0));
        point(menu, 1);
        assertEquals(SELECT, menu.activate(false));
        assertEquals("infinity_pickaxe_hammer", menu.entry(menu.selected()).mode());
    }

    @Test
    void releaseMidClickAndDuplicateButtonUpCannotCrossLayers() {
        var menu = open("infinity_clock");
        point(menu, 2);
        menu.press();
        assertEquals(NONE, menu.activate(false));
        assertEquals(PAGE, menu.activate(true));
        point(menu, 1);
        assertEquals(NONE, menu.activate(true));
        assertTrue(menu.nested());
        assertEquals(PAGE, click(menu, -1));
        menu.newKeyPress();
        point(menu, 0);
        assertEquals(SELECT, menu.activate(false));
    }

    @Test
    void miningAndDropsProjectSeparateSavedValuesAndEachNewHandStartsAtRoot() {
        var menu = open("infinity_pickaxe");
        boolean[] saved = {false, true, true, false};
        assertEquals("infinity_pickaxe_hammer", menu.entry(0).current(saved));
        assertEquals("infinity_pickaxe_fortune", menu.entry(1).current(saved));
        assertEquals(PAGE, click(menu, 0));
        assertArrayEquals(new boolean[]{false, true}, menu.active(saved));
        assertEquals(PAGE, click(menu, -1));
        assertEquals(PAGE, click(menu, 1));
        assertArrayEquals(new boolean[]{true, false}, menu.active(saved));
        assertFalse(open("infinity_pickaxe").nested());
        assertEquals(SELECT, click(open("crystal_pickaxe"), 1));
        assertArrayEquals(new boolean[]{false, true, true, false}, saved);
    }

    @Test
    void onlyTheHubClickReturnsAndEscapeCancelsEitherPage() {
        var menu = open("infinity_clock");
        assertEquals(PAGE, click(menu, 2));
        menu.point(213, 70, ModeWheelMath.layout(427, 240, 6));
        menu.press();
        assertEquals(CANCEL, menu.activate(true));
        assertTrue(menu.nested());
        var wheel = new ModeWheelInteraction();
        wheel.sampleKey(true, true);
        wheel.beginOpen(true);
        assertEquals(ModeWheelInteraction.KeyAction.CONFIRM, wheel.sampleKey(false, true));
        assertEquals(ModeWheelInteraction.KeyAction.REARM, wheel.sampleKey(true, true));
        assertTrue(wheel.onEscape());
        assertEquals(ModeWheelInteraction.KeyAction.NONE, wheel.sampleKey(false, true));
        assertFalse(wheel.onMouseButton(0, 0, true).confirm());
    }
}
