package committee.nova.mods.avaritia.client.screen.craft;

/** All dimensions and texture cuts are in unscaled GUI pixels. */
enum ExtremeCraftLayout {
    FULL(234, 278, 39, 196, 9, 254),
    COMPACT(306, 212, 246, 18, 3, 188);

    private static final int PLAYER_START = 1 + 9 * 9;
    final int width, height, inventoryX, inventoryY;
    private final int columns, hotbarY;

    ExtremeCraftLayout(int width, int height, int inventoryX, int inventoryY, int columns, int hotbarY) {
        this.width = width;
        this.height = height;
        this.inventoryX = inventoryX;
        this.inventoryY = inventoryY;
        this.columns = columns;
        this.hotbarY = hotbarY;
    }

    static ExtremeCraftLayout forHeight(int height) {
        return height < FULL.height ? COMPACT : FULL;
    }

    void placePlayerSlots(SlotPosition position) {
        for (int i = 0; i < 27; i++) {
            position.set(PLAYER_START + i, inventoryX + i % columns * 18, inventoryY + i / columns * 18);
        }
        for (int i = 0; i < 9; i++) {
            position.set(PLAYER_START + 27 + i, 39 + i * 18, hotbarY);
        }
    }

    // A click in the vacated rows must not become a drop outside the window.
    boolean wasInsideOriginal(double x, double y, int screenWidth, int screenHeight) {
        int left = (screenWidth - FULL.width) / 2;
        int top = (screenHeight - FULL.height) / 2;
        return this == COMPACT && x >= left && x < left + FULL.width && y >= top && y < top + FULL.height;
    }

    void draw(Blit blit) {
        if (this == FULL) {
            blit.draw(0, 0, 0, 0, width, height);
            return;
        }
        // Keep the original input grid and arrow. Join the hotbar directly below them.
        blit.draw(0, 0, 0, 0, 234, 189);
        blit.draw(0, 183, 0, 249, 234, 29);

        // Remove six whole columns from a second grid, retaining both frame edges.
        int side = inventoryX - 8;
        blit.draw(side, 0, 0, 0, 25, 183);
        blit.draw(side + 25, 0, 133, 0, 40, 183);
        blit.draw(side + 65, 0, 231, 0, 3, 183);
        // The default texture has transparent corners below the grid. The classic
        // pack fills those corners and has its bottom bevel at the foot of the atlas.
        blit.draw(side, 183, 0, 183, 31, 6);
        blit.draw(side + 41, 183, 207, 183, 27, 6);
        blit.draw(side, 183, 0, 272, 31, 6);
        blit.draw(side + 31, 183, 50, 272, 10, 6);
        blit.draw(side + 41, 183, 207, 272, 27, 6);
    }

    interface SlotPosition {
        void set(int id, int x, int y);
    }

    interface Blit {
        void draw(int x, int y, int u, int v, int width, int height);
    }
}
