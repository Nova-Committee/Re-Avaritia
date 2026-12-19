package committee.nova.mods.avaritia.client.screen.craft;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExtremeCraftLayoutTest {
    private record Cell(int x, int y) {
        int[] pixels(BufferedImage image) {
            return image.getRGB(x - 1, y - 1, 18, 18, null, 0, 18);
        }
    }

    @Test
    void resizeRestoresTheSameMenuIndices() {
        Cell[] slots = new Cell[118];
        for (int height : new int[]{360, 277, 240, 278, 240, 279}) {
            var layout = ExtremeCraftLayout.forHeight(height);
            assertTrue(layout.width <= 320 && layout.height <= height);
            List<Integer> writes = new ArrayList<>();
            layout.placePlayerSlots((id, x, y) -> {
                writes.add(id);
                slots[id] = new Cell(x, y);
            });
            assertEquals(36, writes.size());
            for (int i = 0; i < 36; i++) assertEquals(82 + i, writes.get(i));
            if (height < 278) {
                assertEquals(new Cell(246, 18), slots[82]);
                assertEquals(new Cell(246, 36), slots[85]);
                assertEquals(new Cell(282, 162), slots[108]);
                assertEquals(new Cell(39, 188), slots[109]);
                assertEquals(new Cell(183, 188), slots[117]);
            } else {
                assertEquals(234, layout.width);
                assertEquals(278, layout.height);
                assertEquals(new Cell(39, 196), slots[82]);
                assertEquals(new Cell(39, 214), slots[91]);
                assertEquals(new Cell(183, 232), slots[108]);
                assertEquals(new Cell(39, 254), slots[109]);
                assertEquals(new Cell(183, 254), slots[117]);
            }
        }
    }

    @Test
    void formerEdgeClicksDoNotBecomeOutsideDrops() {
        var compact = ExtremeCraftLayout.forHeight(240);
        assertTrue(compact.wasInsideOriginal(143.5, 234, 427, 240));
        assertTrue(compact.wasInsideOriginal(287.5, 239.5, 427, 240));
        assertTrue(compact.wasInsideOriginal(105, 0, 427, 240));
        assertFalse(compact.wasInsideOriginal(95.99, 239, 427, 240));
        assertFalse(compact.wasInsideOriginal(330, 239, 427, 240));
        assertFalse(ExtremeCraftLayout.forHeight(278).wasInsideOriginal(140, 240, 427, 278));
    }

    @Test
    void actualTexturesAlignWithAllHitBoxes() throws IOException {
        for (String root : List.of("/", "/resourcepacks/avaritia/")) {
            String path = root + "assets/avaritia/textures/gui/craft/extreme_crafting_table_gui.png";
            try (var stream = getClass().getResourceAsStream(path)) {
                assertNotNull(stream, path);
                var texture = ImageIO.read(stream);
                for (var layout : ExtremeCraftLayout.values()) checkLayout(layout, texture);
            }
        }
    }

    private static void checkLayout(ExtremeCraftLayout layout, BufferedImage texture) {
        var image = new BufferedImage(layout.width, layout.height, BufferedImage.TYPE_INT_ARGB);
        var graphics = image.createGraphics();
        try {
            layout.draw((x, y, u, v, w, h) -> graphics.drawImage(texture, x, y, x + w, y + h,
                    u, v, u + w, v + h, null));
        } finally {
            graphics.dispose();
        }
        if (layout == ExtremeCraftLayout.FULL) {
            assertArrayEquals(texture.getRGB(0, 0, 234, 278, null, 0, 234), image.getRGB(0, 0, 234, 278, null, 0, 234));
        } else {
            int side = layout.inventoryX - 8;
            // The title keeps its right cap, but the grid must have the same inset on both sides.
            assertArrayEquals(texture.getRGB(133, 0, 40, 17, null, 0, 40),
                    image.getRGB(side + 25, 0, 40, 17, null, 0, 40));
            assertArrayEquals(texture.getRGB(3, 17, 1, 166, null, 0, 1),
                    image.getRGB(side + 64, 17, 1, 166, null, 0, 1), "inventory frame");
            // Neither end of the hotbar should pierce the bottom of the crafting panel.
            for (int x : new int[]{31, 205}) {
                assertArrayEquals(texture.getRGB(x, 183, 2, 6, null, 0, 2),
                        image.getRGB(x, 183, 2, 6, null, 0, 2), "hotbar joint " + x);
            }
            assertArrayEquals(texture.getRGB(33, 249, 172, 29, null, 0, 172),
                    image.getRGB(33, 183, 172, 29, null, 0, 172));
            // The side panel ends on one continuous bevel, including the joins at x=31 and 41.
            for (int x = 4; x < 64; x++) {
                assertArrayEquals(texture.getRGB(50, 272, 1, 6, null, 0, 1),
                        image.getRGB(side + x, 183, 1, 6, null, 0, 1), "lower edge " + x);
            }
            for (int x = 0; x < 68; x++) {
                assertEquals(texture.getRGB(50, 277), image.getRGB(side + x, 188), "base " + x);
            }
        }
        assertArrayEquals(texture.getRGB(0, 0, 234, 183, null, 0, 234), image.getRGB(0, 0, 234, 183, null, 0, 234));
        List<Cell> cells = new ArrayList<>();
        cells.add(new Cell(206, 89));
        for (int i = 0; i < 81; i++) cells.add(new Cell(8 + 18 * (i % 9), 18 + 18 * (i / 9)));
        layout.placePlayerSlots((id, x, y) -> cells.add(new Cell(x, y)));
        assertEquals(118, cells.size());
        int[] frame = new Cell(39, 196).pixels(texture);
        for (int i = 1; i < cells.size(); i++) {
            var cell = cells.get(i);
            assertArrayEquals(frame, cell.pixels(image), "slot " + i);
            for (int j = 0; j < i; j++) {
                var other = cells.get(j);
                assertTrue(Math.abs(cell.x - other.x) >= 18 || Math.abs(cell.y - other.y) >= 18);
            }
        }
    }
}
