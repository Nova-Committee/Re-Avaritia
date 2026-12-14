package committee.nova.mods.avaritia.client.screen;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;

import static com.mojang.blaze3d.platform.InputConstants.*;
import static committee.nova.mods.avaritia.client.screen.TesseractPanel.*;
import static org.junit.jupiter.api.Assertions.*;

class TesseractPanelTest {
    @Test
    void fullPanelKeepsTheInventoryAndCraftingAtlas() throws IOException {
        assertEquals(new TesseractPanel(213, 59, 1F), fit(640, 400));
        assertEquals(281, HEIGHT);
        assertEquals(193, INVENTORY_TITLE_Y);
        assertEquals(193, CRAFTING_TOGGLE_Y);
        assertEquals(257, VIEW_Y);
        try (var input = getClass().getResourceAsStream("/assets/avaritia/textures/gui/chest/channel_panel.png")) {
            assertNotNull(input);
            BufferedImage atlas = ImageIO.read(input);
            for (boolean crafting : new boolean[]{false, true}) {
                BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
                for (var slice : background(crafting)) {
                    copy(atlas, image, 0, slice.sourceY(), slice.destinationY(), WIDTH, slice.height());
                }
                copy(atlas, image, CONTROL_X, CONTROL_COLUMN_TEXTURE_Y, CRAFTING_TOGGLE_Y, CONTROL_SIZE, CONTROL_COLUMN_HEIGHT);
                for (int y = 0; y < HEIGHT; y++) {
                    for (int x = 3; x < WIDTH - 3; x++) assertNotEquals(0, image.getRGB(x, y));
                }
                for (int y = 133; y < HEIGHT; y++) {
                    int sourceY = y >= 255 ? y - 65 : y >= 201 ? y - 76 : y >= 185 ? y + 31
                            : crafting ? y - 64 : y < 170 ? y - 102 : 122 + (y - 170) % 6;
                    for (int x = 0; x < WIDTH; x++) {
                        boolean control = x >= 198 && x < 214 && y >= 193 && y < 273;
                        assertEquals(atlas.getRGB(x, control ? y - 65 : sourceY), image.getRGB(x, y));
                    }
                }
                for (int y = 193; y < 201; y++) {
                    for (int x = 24; x < 72; x++) assertEquals(0xFFC6C6C6, image.getRGB(x, y));
                }
            }
        }
    }

    private static void copy(BufferedImage atlas, BufferedImage panel, int x, int sourceY, int y, int w, int h) {
        panel.setRGB(x, y, w, h, atlas.getRGB(x, sourceY, w, h, null, 0, w), 0, w);
    }

    @Test
    void scaledCellsUseOneSharedEdgeAndKeepAllActionsInsideTheScreen() {
        for (int[] window : new int[][]{{640, 400}, {427, 240}, {427, 267}, {320, 280}, {218, 281}, {200, 300}}) {
            int w = window[0], h = window[1];
            var p = fit(w, h);
            assertTrue(p.left() >= 0 && p.top() >= 0 && p.x(WIDTH) <= w && p.y(HEIGHT) <= h);
            for (boolean craft : new boolean[]{false, true}) {
                boolean[][] used = new boolean[h][w];
                claim(p, used, SEARCH_X, SEARCH_Y, SEARCH_WIDTH, SEARCH_HEIGHT);
                for (int i = 0; i < 5; i++) claim(p, used, CONTROL_X, CRAFTING_TOGGLE_Y + i * 16, 16, 16);
                for (int i = 0; i < (craft ? 77 : 99); i++) claim(p, used, 7 + i % 11 * 17, 17 + i / 11 * 17, 17, 17);
                for (int i = 0; i < 36; i++) claim(p, used, 23 + i % 9 * 17, i < 27 ? 204 + i / 9 * 17 : 256, 17, 17);
                if (!craft) continue;
                for (int i = 0; i < 9; i++) claim(p, used, 92 + i % 3 * 17, 136 + i / 3 * 17, 17, 17);
                for (int i = 0; i < 5; i++) claim(p, used, i == 2 || i == 3 ? 58 : 7, i == 4 ? 170 : 136 + i % 2 * 17, 17, 17);
                claim(p, used, 161, 153, 17, 17);
                for (int y : new int[]{CRAFT_TO_CHANNEL_Y, CRAFT_TO_INVENTORY_Y, CRAFT_AND_DROP_Y}) {
                    claim(p, used, CRAFT_BUTTON_X, y, CRAFT_BUTTON_WIDTH, CRAFT_BUTTON_HEIGHT);
                }
            }
        }
    }

    private static void claim(TesseractPanel p, boolean[][] used, int x, int y, int width, int height) {
        int right = p.x(x) + p.width(x, width), bottom = p.y(y) + p.height(y, height);
        assertTrue(p.contains(right - 0.01, bottom - 0.01, x, y, width, height));
        assertFalse(p.contains(right, p.y(y), x, y, width, height));
        assertFalse(p.contains(p.x(x), bottom, x, y, width, height));
        for (int j = p.y(y); j < bottom; j++) {
            for (int i = p.x(x); i < right; i++) {
                assertFalse(used[j][i]);
                assertTrue(p.contains(i, j, x, y, width, height));
                int localX = p.unscale(i + 0.99, p.left()) - p.left();
                int localY = p.unscale(j + 0.99, p.top()) - p.top();
                assertTrue(localX >= x && localX < x + width && localY >= y && localY < y + height);
                used[j][i] = true;
            }
        }
    }

    @Test
    void leftRightAndShiftSendAllTwelveOriginalMenuButtons() {
        int[][] expected = {{8, 7, 9, 6}, {12, 11, 13, 10}, {16, 15, 17, 14}};
        for (int i = 0; i < 3; i++) {
            assertEquals(-1, craftButton(i, MOUSE_BUTTON_MIDDLE, false));
            for (int click = 0; click < 4; click++) {
                int button = click % 2 == 1 ? MOUSE_BUTTON_RIGHT : MOUSE_BUTTON_LEFT;
                assertEquals(expected[i][click], craftButton(i, button, click >= 2));
            }
        }
    }
}
