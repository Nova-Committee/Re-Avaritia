package committee.nova.mods.avaritia.client.screen;

import java.util.ArrayList;
import java.util.List;

/** All coordinates are local to the panel. Never resize the window or change the player's GUI scale. */
record TesseractScreenLayout(boolean compact) {
    static final int WIDTH = 218;
    static final int HEIGHT = 278;
    static final int COMPACT_HEIGHT = 240;
    static final int PITCH = 17;
    static final int SEARCH_X = 104;
    static final int SEARCH_Y = 4;
    static final int SEARCH_WIDTH = 90;
    static final int SEARCH_HEIGHT = 12;
    static final int CONTROL_SIZE = 16;
    static final int CRAFT_BUTTON_WIDTH = 16;
    static final int CRAFT_BUTTON_HEIGHT = 9;
    static final int ICON_TEXTURE_X = 219;
    static final int ACTIVE_ICON_TEXTURE_X = 235;
    static final int CRAFTING_ICON_TEXTURE_Y = 27;
    static final int LOCK_ICON_TEXTURE_Y = 43;
    static final int CHANNEL_ICON_TEXTURE_Y = 59;
    static final int SORT_ICON_TEXTURE_Y = 75;
    static final int VIEW_ICON_TEXTURE_Y = 203;
    static final int CRAFT_TO_CHANNEL_TEXTURE_Y = 0;
    static final int CRAFT_AND_DROP_TEXTURE_Y = 9;
    static final int CRAFT_TO_INVENTORY_TEXTURE_Y = 18;

    static TesseractScreenLayout forHeight(int height) {
        return new TesseractScreenLayout(height < HEIGHT);
    }

    int height() { return compact ? COMPACT_HEIGHT : HEIGHT; }
    int inventoryX() { return compact ? 60 : 23; }
    int inventoryY() { return compact ? 169 : 201; }
    int hotbarY() { return compact ? 220 : 253; }
    int craftX() { return compact ? 6 : 92; }
    int controlX(int index) { return compact ? 6 + index % 3 * 18 : 198; }
    int controlY(int index) { return compact ? 199 + index / 3 * 18 : 190 + index * CONTROL_SIZE; }
    int craftButtonX(int index) { return compact ? 94 + index * 18 : 179; }
    int craftButtonY(int index) { return compact ? 149 : 143 + index * 13; }

    // The menu keeps its original logical coordinates and slot indices across a resize.
    int playerX(int x) { return inventoryX() + x - 23; }
    int playerY(int y) { return y == 253 ? hotbarY() : inventoryY() + y - 201; }
    int craftingX(int x) { return craftX() + (x == 161 ? 68 : x - 92); }
    int gridY(int y) { return compact ? y - 1 : y; }

    /** Keep the storage grid and its 11-column scroll stride in both sizes. */
    List<Slice> background(boolean crafting) {
        List<Slice> slices = new ArrayList<>();
        slices.add(new Slice(0, 0, 0, 0, WIDTH, gridY(17)));
        for (int row = 0; row < 9; row += 3) {
            int rows = row == 6 && crafting ? 1 : 3;
            slices.add(new Slice(0, gridY(17 + row * PITCH), 0, 17, WIDTH, rows * PITCH));
        }
        int bottom = compact ? 237 : 198;
        for (int y = gridY(crafting ? 136 : 170); y < bottom; y += 16) {
            slices.add(new Slice(0, y, 0, 216, WIDTH, Math.min(16, bottom - y)));
        }
        if (crafting) {
            // Only the 3x3 grid, arrow and output exist in the menu. The old atlas also has unused slots.
            slices.add(new Slice(craftX(), gridY(136), 92, 71, 51, 51));
            slices.add(new Slice(craftX() + 51, gridY(153), 143, 88, 34, 17));
        }
        if (compact) {
            slices.add(new Slice(inventoryX(), inventoryY(), 23, 128, 9 * PITCH, 3 * PITCH));
            slices.add(new Slice(inventoryX(), hotbarY(), 23, 191, 9 * PITCH, PITCH));
            slices.add(new Slice(0, bottom, 0, 213, WIDTH, 3));
        } else {
            slices.add(new Slice(0, 198, 0, 125, WIDTH, 54));
            slices.add(new Slice(0, 252, 0, 190, WIDTH, 26));
        }
        for (int i = 0; i < 5; i++) {
            slices.add(new Slice(controlX(i), controlY(i), 198, 128 + i * CONTROL_SIZE, CONTROL_SIZE, CONTROL_SIZE));
        }
        return List.copyOf(slices);
    }

    static int toggleTextureX(boolean active) {
        return active ? ACTIVE_ICON_TEXTURE_X : ICON_TEXTURE_X;
    }

    static int sortTextureY(int sortType) {
        return SORT_ICON_TEXTURE_Y + (sortType & 7) * CONTROL_SIZE;
    }

    static int viewTextureY(int viewType) {
        return VIEW_ICON_TEXTURE_Y + Math.floorMod(viewType, 3) * CONTROL_SIZE;
    }

    record Slice(int x, int y, int u, int v, int width, int height) { }
}
