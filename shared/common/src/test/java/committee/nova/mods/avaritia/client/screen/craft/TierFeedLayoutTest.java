package committee.nova.mods.avaritia.client.screen.craft;

import committee.nova.mods.avaritia.api.client.screen.component.PortableLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static committee.nova.mods.avaritia.client.screen.craft.TierFeedAction.*;
import static committee.nova.mods.avaritia.client.screen.craft.TierFeedInput.Bar;
import static org.junit.jupiter.api.Assertions.*;

class TierFeedLayoutTest {
    @Test
    void everyCellUsesTheDrawnBoxIncludingFractionalEdges() {
        for (int side : new int[]{3, 5, 7, 9}) {
            for (int width : new int[]{320, 427}) {
                var layout = TierFeedLayout.centered(width, 240, side * side, Bar.MAIN);
                int left = width / 2 - side * 9, top = 120 - side * 9;
                int expectedWidth = switch (side) { case 3 -> 144; case 5 -> 152; case 7 -> 160; default -> 192; };
                assertEquals(new ScreenRectangle((width - expectedWidth) / 2, top - 30, expectedWidth, 60 + side * 18), layout.panel());
                assertEquals(new ScreenRectangle(left, top, 18 * side, 18 * side), layout.grid());
                for (int i = 0; i < side * side; i++) {
                    int x = left + i % side * 18;
                    int y = top + i / side * 18;
                    assertEquals(x, layout.x(i));
                    assertEquals(y, layout.y(i));
                    assertEquals(i, layout.indexAt(x, y));
                    assertEquals(i, layout.indexAt(x + 17.99, y + 17.99));
                    assertEquals(i % side == side - 1 ? -1 : i + 1, layout.indexAt(x + 18, y));
                    assertEquals(i / side == side - 1 ? -1 : i + side, layout.indexAt(x, y + 18));
                }
                assertEquals(-1, layout.indexAt(layout.x(0) - 0.01, layout.y(0)));
                assertEquals(-1, layout.indexAt(layout.x(0), layout.y(0) - 0.01));
                assertEquals(side * side / 2, layout.indexAt(width / 2, 120));
            }
        }
    }

    @Test
    void arrowsStopAtEdgesInsteadOfWrappingToTheNextRow() {
        for (int side : new int[]{3, 5, 7, 9}) {
            var layout = TierFeedLayout.centered(320, 240, side * side, Bar.EDIT);
            int last = side * side - 1;
            assertEquals(side * side / 2, layout.move(-1, 0, 1));
            assertEquals(side, layout.move(side, -1, 0));
            assertEquals(side - 1, layout.move(side - 1, 1, 0));
            assertEquals(1, layout.move(1, 0, -1));
            assertEquals(last, layout.move(last, 0, 1));
            assertEquals(last - 1, layout.move(last, -1, 0));
            assertEquals(last - side, layout.move(last, 0, -1));
            assertEquals(1, layout.move(0, 1, 0));
            assertEquals(side, layout.move(0, 0, 1));
        }
    }

    @Test
    void onlyTheVisibleControlsUseSpaceAndChangingToolsNeverMovesTheGrid() {
        assertEquals(List.of(APPLY, MORE, BACK, TOGGLE), Bar.MAIN.actions);
        for (int side : new int[]{3, 5, 7, 9}) {
            for (int width : new int[]{320, 427}) {
                for (int height : new int[]{240, 277, 278, 360}) {
                    var main = TierFeedLayout.centered(width, height, side * side, Bar.MAIN);
                    for (var bar : Bar.values()) {
                        var layout = TierFeedLayout.centered(width, height, side * side, bar);
                        var panel = layout.panel();
                        assertEquals(main.grid(), layout.grid());
                        assertTrue(panel.left() >= 0 && panel.right() <= width);
                        assertTrue(panel.top() >= 0 && panel.bottom() <= height);
                        var occupied = new ArrayList<>(List.of(layout.grid()));
                        if (bar == Bar.EDIT) occupied.add(layout.quantity());
                        if (bar == Bar.REPLACE || bar == Bar.RESET) occupied.add(layout.question());
                        for (var action : bar.actions) occupied.add(layout.control(action));
                        for (int i = 1; i < occupied.size(); i++) {
                            var area = occupied.get(i);
                            assertTrue(area.left() >= panel.left() + 8 && area.right() <= panel.right() - 8);
                            assertTrue(area.top() >= panel.top() + 6 && area.bottom() <= panel.bottom() - 6);
                            for (int j = 0; j < i; j++) assertSeparate(area, occupied.get(j));
                            assertEquals(-1, layout.indexAt(area.left(), area.top()));
                        }
                    }
                }
            }
        }
    }

    @Test
    void aDoubleClickAnywhereOnAnInitiatorCannotConfirmItOnAnyTable() {
        for (int side : new int[]{3, 5, 7, 9}) {
            for (int width : new int[]{320, 427}) {
                for (var action : List.of(APPLY, REMEMBER, CLEAR)) {
                    var source = TierFeedLayout.centered(width, 240, side * side, action == APPLY ? Bar.MAIN : Bar.EXTRA);
                    var dialog = TierFeedLayout.centered(width, 240, side * side, action == CLEAR ? Bar.RESET : Bar.REPLACE);
                    var start = source.control(action);
                    var check = dialog.control(CONFIRM);
                    assertSeparate(start, check);
                    assertTrue(start.right() + 2 <= check.left());
                    assertEquals(new ScreenRectangle(width / 2 + 70, 126 + side * 9, 18, 18), check);
                    for (int x = start.left(); x < start.right(); x++) {
                        checkDoubleClick(source, dialog, action, x, start.top());
                        checkDoubleClick(source, dialog, action, x + 0.99, start.bottom() - 0.01);
                    }
                    if (action == APPLY) {
                        var fresh = new TierFeedInput();
                        var result = click(fresh, source, new TierFeedInput.Grid(true, false, false), start.left() + 1, start.top() + 9);
                        assertEquals(APPLY, result);
                        assertNull(fresh.pending());
                    }
                }
            }
        }
    }

    private static void checkDoubleClick(TierFeedLayout source, TierFeedLayout dialog, TierFeedAction action,
                                         double x, double y) {
        var input = new TierFeedInput();
        var grid = new TierFeedInput.Grid(true, true, true);
        if (action != APPLY) input.request(MORE, grid);
        assertNull(click(input, source, grid, x, y));
        assertEquals(action, input.pending());
        assertNull(click(input, dialog, grid, x, y));
        if (PortableLayout.contains(dialog.control(CANCEL), x, y)) {
            assertNull(input.pending());
            assertNull(click(input, source, grid, x, y));
        }
        assertEquals(action, input.pending());
        var check = dialog.control(CONFIRM);
        var confirmed = click(input, dialog, grid, check.left() + 9, check.top() + 9);
        assertEquals(action, confirmed);
        var sent = new ArrayList<Integer>();
        confirmed.send(input.selected(), grid.enabled(), false, sent::add);
        assertEquals(List.of(action == APPLY ? 94 : action == REMEMBER ? 83 : 85), sent);
        assertEquals(Bar.MAIN, input.bar());
    }

    private static TierFeedAction click(TierFeedInput input, TierFeedLayout layout, TierFeedInput.Grid grid,
                                        double x, double y) {
        assertEquals(input.bar(), layout.bar());
        for (var action : input.bar().actions) {
            if (PortableLayout.contains(layout.control(action), x, y)) return input.request(action, grid);
        }
        return null;
    }

    @Test
    void theFourFeedTabStatesHaveTheirOwnGlyphInBothPacks() throws IOException {
        String root = "/assets/avaritia/textures/gui/machine/";
        assertNull(getClass().getResource("/resourcepacks/avaritia" + root + "tier_feed_tab.png"));
        try (var feed = getClass().getResourceAsStream(root + "tier_feed_tab.png");
             var sides = getClass().getResourceAsStream(root + "side_config.png")) {
            assertNotNull(feed);
            assertNotNull(sides);
            var atlas = ImageIO.read(feed);
            var compressor = ImageIO.read(sides);
            assertEquals(40, atlas.getWidth());
            assertEquals(48, atlas.getHeight());
            var states = new HashSet<Integer>();
            for (int v : new int[]{0, 24}) {
                int[] original = compressor.getRGB(158, v + 3, 16, 16, null, 0, 16);
                for (int u : new int[]{0, 20}) {
                    int[] glyph = atlas.getRGB(u + 2, v + 3, 16, 16, null, 0, 16);
                    assertFalse(Arrays.equals(original, glyph));
                    assertTrue(states.add(Arrays.hashCode(glyph)));
                }
                assertNotEquals(atlas.getRGB(9, v + 19), atlas.getRGB(29, v + 19));
            }
        }
    }

    @Test
    void tabUsesTheLeftGutterOrTheSpaceBesideTheCompactHotbar() {
        assertEquals(new ScreenRectangle(52, 36, 20, 24), TierFeedLayout.tab(72, 36, 176));
        assertEquals(new ScreenRectangle(52, 17, 20, 24), TierFeedLayout.tab(72, 17, 176));
        assertEquals(new ScreenRectangle(40, 0, 20, 24), TierFeedLayout.tab(60, -1, 200));
        for (int width : new int[]{320, 345, 346, 427}) {
            for (int height : new int[]{240, 277, 278, 360}) {
                var table = ExtremeCraftLayout.forHeight(height);
                int left = (width - table.width) / 2, top = (height - table.height) / 2;
                var tab = TierFeedLayout.tab(left, top, table.width);
                assertEquals(left < 20 ? 0 : left - 20, tab.left());
                assertEquals(left < 20 ? top + 185 : top, tab.top());
                assertTrue(tab.left() >= 0 && tab.top() >= 0 && tab.bottom() <= height);
                assertSeparate(tab, new ScreenRectangle(left + 7, top + 17, 162, 162));
                assertSeparate(tab, new ScreenRectangle(left + 205, top + 88, 18, 18));
                assertSeparate(tab, new ScreenRectangle(left + 174, top + 90, 22, 12));
                table.placePlayerSlots((id, x, y) ->
                        assertSeparate(tab, new ScreenRectangle(left + x - 1, top + y - 1, 18, 18)));
            }
        }
    }

    private static void assertSeparate(ScreenRectangle a, ScreenRectangle b) {
        assertTrue(a.right() <= b.left() || b.right() <= a.left() || a.bottom() <= b.top() || b.bottom() <= a.top(),
                () -> a + " overlaps " + b);
    }
}
