package committee.nova.mods.avaritia.client.screen.craft;

import committee.nova.mods.avaritia.api.client.screen.component.PortableLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/** All positions are in GUI pixels. The grid is a rule editor, not a set of menu slots. */
record TierFeedLayout(ScreenRectangle panel, ScreenRectangle grid, int side) {
    static final int CELL = 18;
    static final int TOOLS = 178;
    static final int TOOL_WIDTH = 114;

    static ScreenRectangle tab(int left, int top, int imageWidth) {
        // Compact 9x9 can leave just seven pixels at either edge. The first hotbar
        // slot starts at (39,188), leaving a clear strip to its left in both packs.
        if (imageWidth == ExtremeCraftLayout.COMPACT.width && left < 20) {
            return new ScreenRectangle(0, top + 185, 20, 24);
        }
        return new ScreenRectangle(left - 20, Math.max(0, top), 20, 24);
    }

    static TierFeedLayout centered(int width, int height, int slots) {
        int side = (int) Math.sqrt(slots);
        int edge = side * CELL;
        int pad = (9 * CELL - edge) / 2;
        var panel = new ScreenRectangle((width - 300) / 2, (height - 210) / 2, 300, 210);
        var grid = new ScreenRectangle(panel.left() + 8 + pad, panel.top() + 24 + pad, edge, edge);
        return new TierFeedLayout(panel, grid, side);
    }

    int x(int index) {
        return grid.left() + index % side * CELL;
    }

    int y(int index) {
        return grid.top() + index / side * CELL;
    }

    int indexAt(double x, double y) {
        if (!PortableLayout.contains(grid, x, y)) return -1;
        return (int) (x - grid.left()) / CELL + (int) (y - grid.top()) / CELL * side;
    }

    int move(int selected, int dx, int dy) {
        int col = Math.max(0, Math.min(side - 1, selected % side + dx));
        int row = Math.max(0, Math.min(side - 1, selected / side + dy));
        return row * side + col;
    }

    ScreenRectangle control(TierFeedAction action) {
        return PortableLayout.translate(action.bounds, panel.left(), panel.top());
    }
}
