package committee.nova.mods.avaritia.client.screen.craft;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TierFeedLayoutTest {
    @Test
    void everyCellUsesTheDrawnBoxIncludingFractionalEdges() {
        for (int side : new int[]{3, 5, 7, 9}) {
            for (int width : new int[]{320, 427}) {
                var layout = TierFeedLayout.centered(width, 240, side * side);
                int left = width == 320 ? 10 : 63;
                int pad = (9 - side) * 9;
                assertEquals(new ScreenRectangle(left, 15, 300, 210), layout.panel());
                assertEquals(new ScreenRectangle(left + 8 + pad, 39 + pad, 18 * side, 18 * side), layout.grid());
                for (int i = 0; i < side * side; i++) {
                    int x = left + 8 + pad + i % side * 18;
                    int y = 39 + pad + i / side * 18;
                    assertEquals(x, layout.x(i));
                    assertEquals(y, layout.y(i));
                    assertEquals(i, layout.indexAt(x, y));
                    assertEquals(i, layout.indexAt(x + 17.99, y + 17.99));
                    assertEquals(i % side == side - 1 ? -1 : i + 1, layout.indexAt(x + 18, y));
                    assertEquals(i / side == side - 1 ? -1 : i + side, layout.indexAt(x, y + 18));
                }
                assertEquals(-1, layout.indexAt(layout.x(0) - 0.01, layout.y(0)));
                assertEquals(-1, layout.indexAt(layout.x(0), layout.y(0) - 0.01));
                assertEquals(side * side / 2, layout.indexAt(left + 89, 120));
            }
        }
    }

    @Test
    void arrowsStopAtEdgesInsteadOfWrappingToTheNextRow() {
        for (int side : new int[]{3, 5, 7, 9}) {
            var layout = TierFeedLayout.centered(320, 240, side * side);
            int last = side * side - 1;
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
    void controlsStayInsideThePanelAndClearTheGridAndDetails() {
        for (int height : new int[]{240, 277, 278, 360}) {
            var layout = TierFeedLayout.centered(320, height, 81);
            var panel = layout.panel();
            var occupied = new ArrayList<>(List.of(layout.grid(),
                    new ScreenRectangle(panel.left() + 178, panel.top() + 95, 114, 33)));
            for (var action : TierFeedAction.values()) {
                var button = layout.control(action);
                assertTrue(button.left() >= panel.left() + 178 && button.right() <= panel.right() - 8);
                assertTrue(button.top() >= panel.top() + 8 && button.bottom() <= panel.bottom() - 8);
                for (var other : occupied) assertSeparate(button, other);
                assertEquals(-1, layout.indexAt(button.left(), button.top()));
                occupied.add(button);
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
