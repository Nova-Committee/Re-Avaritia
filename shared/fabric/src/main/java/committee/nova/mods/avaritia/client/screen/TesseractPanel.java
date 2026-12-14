package committee.nova.mods.avaritia.client.screen;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;

/** The NeoForge 1.21.1 atlas in local coordinates. Only the terminal is scaled. */
record TesseractPanel(int left, int top, float scale) {
    static final int PITCH = 17;
    static final int TITLE_X = 8;
    static final int TITLE_Y = 5;
    static final int INVENTORY_TITLE_X = 23;
    static final int INVENTORY_TITLE_Y = 193;
    static final int WIDTH = 218;
    static final int HEIGHT = 281;

    static final int SEARCH_X = 104;
    static final int SEARCH_Y = 4;
    static final int SEARCH_WIDTH = 90;
    static final int SEARCH_HEIGHT = 12;

    static final int CONTROL_X = 198;
    static final int CONTROL_SIZE = 16;
    static final int CONTROL_COLUMN_HEIGHT = 5 * CONTROL_SIZE;
    // Keep the last control level with the hotbar frame and eight pixels above the panel bottom.
    static final int CRAFTING_TOGGLE_Y = HEIGHT - 8 - CONTROL_COLUMN_HEIGHT;
    static final int LOCK_Y = CRAFTING_TOGGLE_Y + CONTROL_SIZE;
    static final int CHANNEL_Y = LOCK_Y + CONTROL_SIZE;
    static final int SORT_Y = CHANNEL_Y + CONTROL_SIZE;
    static final int VIEW_Y = SORT_Y + CONTROL_SIZE;
    static final int CONTROL_COLUMN_TEXTURE_Y = 128;

    static final int ICON_TEXTURE_X = 219;
    static final int ACTIVE_ICON_TEXTURE_X = 235;
    static final int CRAFTING_ICON_TEXTURE_Y = 27;
    static final int LOCK_ICON_TEXTURE_Y = 43;
    static final int CHANNEL_ICON_TEXTURE_Y = 59;
    static final int SORT_ICON_TEXTURE_Y = 75;
    static final int VIEW_ICON_TEXTURE_Y = 203;

    static final int CRAFT_BUTTON_X = 179;
    static final int CRAFT_BUTTON_WIDTH = 16;
    static final int CRAFT_BUTTON_HEIGHT = 9;
    static final int CRAFT_TO_CHANNEL_Y = 143;
    static final int CRAFT_TO_INVENTORY_Y = 156;
    static final int CRAFT_AND_DROP_Y = 169;
    static final int CRAFT_TO_CHANNEL_TEXTURE_Y = 0;
    static final int CRAFT_AND_DROP_TEXTURE_Y = 9;
    static final int CRAFT_TO_INVENTORY_TEXTURE_Y = 18;

    private static final BackgroundSlice[] STORAGE_BACKGROUND = {
            new BackgroundSlice(0, 0, 68),
            new BackgroundSlice(68, 17, 51),
            new BackgroundSlice(119, 17, 51),
            new BackgroundSlice(170, 122, 6),
            new BackgroundSlice(176, 122, 6),
            new BackgroundSlice(182, 122, 3),
            new BackgroundSlice(185, 216, 16),
            new BackgroundSlice(201, 125, 54),
            new BackgroundSlice(255, 190, 26)
    };

    private static final BackgroundSlice[] CRAFTING_BACKGROUND = {
            new BackgroundSlice(0, 0, 68),
            new BackgroundSlice(68, 17, 51),
            new BackgroundSlice(119, 17, 17),
            new BackgroundSlice(133, 69, 52),
            new BackgroundSlice(185, 216, 16),
            new BackgroundSlice(201, 125, 54),
            new BackgroundSlice(255, 190, 26)
    };

    static TesseractPanel fit(int width, int height) {
        float scale = Math.min(1F, Math.min((float) width / WIDTH, (float) height / HEIGHT));
        int free = width - Math.round(WIDTH * scale);
        return new TesseractPanel(Math.min(free, (free + 4) / 2), (height - Math.round(HEIGHT * scale)) / 2, scale);
    }

    // Round shared edges once. Never add a rounded width to the start of a cell.
    int x(int local) { return left + Math.round(local * scale); }
    int y(int local) { return top + Math.round(local * scale); }
    int width(int x, int width) { return x(x + width) - x(x); }
    int height(int y, int height) { return y(y + height) - y(y); }

    // 1.20.1 needs the last local pixel whose rounded screen edge has been reached.
    int unscale(double screen, int origin) {
        return origin + (int) Math.ceil((Math.floor(screen) - origin + 0.5) / scale) - 1;
    }

    boolean contains(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x(x) && mouseX < x(x + width) && mouseY >= y(y) && mouseY < y(y + height);
    }

    static int craftButton(int row, int button, boolean shift) {
        if (button != MOUSE_BUTTON_LEFT && button != MOUSE_BUTTON_RIGHT) return -1;
        boolean right = button == MOUSE_BUTTON_RIGHT;
        return 6 + row * 4 + (right ? (shift ? 0 : 1) : (shift ? 3 : 2));
    }

    static BackgroundSlice[] background(boolean crafting) {
        return crafting ? CRAFTING_BACKGROUND : STORAGE_BACKGROUND;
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

    record BackgroundSlice(int destinationY, int sourceY, int height) {
    }
}
