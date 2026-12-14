package committee.nova.mods.avaritia.client.screen;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import static committee.nova.mods.avaritia.client.screen.TesseractScreenLayout.*;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("超立方体标题与完整背景")
class TesseractScreenLayoutTest {
    @Test
    @DisplayName("两种高度、两种模式下所有背包格和快捷栏都保留原图及底边")
    void bothModesRenderCompleteInventoryAndHotbarAtlas() throws IOException {
        BufferedImage atlas = atlas();
        for (int height : new int[]{240, 277, 278, 480}) {
            var layout = forHeight(height);
            assertEquals(height < 278 ? 240 : 278, layout.height());
            for (boolean crafting : new boolean[]{false, true}) {
                BufferedImage panel = compose(atlas, layout, crafting);
                for (int row = 0; row < 4; row++) {
                    int sourceY = row == 3 ? 191 : 128 + row * 17;
                    int targetY = layout.playerY(row == 3 ? 253 : 201 + row * 17);
                    assertRegion(atlas, panel, 23, sourceY, layout.playerX(23), targetY, 153, 17);
                }
                assertRegion(atlas, panel, 0, 213, 0, layout.height() - 3, WIDTH, 3);
                for (int i = 0; i < 5; i++) {
                    assertRegion(atlas, panel, 198, 128 + i * 16, layout.controlX(i), layout.controlY(i), 16, 16);
                }
                if (!layout.compact()) {
                    assertRegion(atlas, panel, 0, 125, 0, 198, 198, 54);
                    assertRegion(atlas, panel, 0, 190, 0, 252, 198, 26);
                    assertEquals(254, layout.controlY(4));
                    for (int y = 190; y < 199; y++) {
                        for (int x = 24; x < 72; x++) assertEquals(0xFFC6C6C6, panel.getRGB(x, y));
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("合成模式保留第七行及完整九格、箭头和结果，普通模式保留第九行")
    void craftingModuleKeepsOriginalTextureCoordinates() throws IOException {
        BufferedImage atlas = atlas();
        for (int height : new int[]{240, 480}) {
            var layout = forHeight(height);
            BufferedImage panel = compose(atlas, layout, true);
            assertRegion(atlas, panel, 7, 17, 7, layout.gridY(119), 187, 17);
            assertRegion(atlas, panel, 92, 71, layout.craftingX(92), layout.gridY(136), 51, 51);
            assertRegion(atlas, panel, 143, 88, layout.craftingX(161) - 17, layout.gridY(153), 34, 17);
            assertRegion(atlas, compose(atlas, layout, false), 7, 17, 7, layout.gridY(153), 187, 17);
        }
    }

    @Test
    @DisplayName("所有活动槽、搜索及按钮在面板内且命中区域互不重叠")
    void everyActiveCellAndControlOwnsItsHitArea() {
        for (int height : new int[]{240, 277, 278, 480, 540}) {
            var layout = forHeight(height);
            for (boolean crafting : new boolean[]{false, true}) {
                boolean[][] used = new boolean[layout.height()][WIDTH];
                claim(used, SEARCH_X, SEARCH_Y, SEARCH_WIDTH, SEARCH_HEIGHT);
                for (int i = 0; i < 5; i++) claim(used, layout.controlX(i), layout.controlY(i), 16, 16);
                for (int i = 0; i < (crafting ? 77 : 99); i++) {
                    claim(used, 7 + i % 11 * 17, layout.gridY(17 + i / 11 * 17), PITCH, PITCH);
                }
                for (int i = 0; i < 36; i++) {
                    claim(used, layout.playerX(23 + i % 9 * 17), layout.playerY(i < 27 ? 201 + i / 9 * 17 : 253), PITCH, PITCH);
                }
                if (!crafting) continue;
                for (int i = 0; i < 9; i++) claim(used, layout.craftingX(92 + i % 3 * 17), layout.gridY(136 + i / 3 * 17), PITCH, PITCH);
                claim(used, layout.craftingX(161), layout.gridY(153), PITCH, PITCH);
                for (int i = 0; i < 3; i++) claim(used, layout.craftButtonX(i), layout.craftButtonY(i), 16, 9);
            }
        }
    }

    private static void claim(boolean[][] used, int x, int y, int width, int height) {
        for (int j = y; j < y + height; j++) {
            for (int i = x; i < x + width; i++) {
                assertFalse(used[j][i]);
                used[j][i] = true;
            }
        }
    }

    private static BufferedImage atlas() throws IOException {
        try (InputStream input = TesseractScreenLayoutTest.class.getResourceAsStream(
                "/assets/avaritia/textures/gui/chest/channel_panel.png")) {
            assertNotNull(input);
            return ImageIO.read(input);
        }
    }

    private static void assertRegion(BufferedImage atlas, BufferedImage panel, int u, int v, int x, int y, int w, int h) {
        assertArrayEquals(atlas.getRGB(u, v, w, h, null, 0, w), panel.getRGB(x, y, w, h, null, 0, w));
    }

    private static BufferedImage compose(BufferedImage atlas, TesseractScreenLayout layout, boolean crafting) {
        BufferedImage panel = new BufferedImage(WIDTH, layout.height(), BufferedImage.TYPE_INT_ARGB);
        for (Slice slice : layout.background(crafting)) {
            int w = slice.width(), h = slice.height();
            panel.setRGB(slice.x(), slice.y(), w, h, atlas.getRGB(slice.u(), slice.v(), w, h, null, 0, w), 0, w);
        }
        for (int y = 0; y < layout.height(); y++) {
            for (int x = 3; x < WIDTH - 3; x++) assertNotEquals(0, panel.getRGB(x, y));
        }
        return panel;
    }
}
