package committee.nova.mods.avaritia.client.screen.craft;

import committee.nova.mods.avaritia.api.client.screen.component.PortableLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;

import static committee.nova.mods.avaritia.client.screen.craft.TierFeedInput.Bar;

/** All positions are in GUI pixels. Only the footer changes mode. The grid never moves beneath the pointer. */
record TierFeedLayout(ScreenRectangle panel, ScreenRectangle grid, int side, Bar bar) {
    static final int CELL = 18;

    static ScreenRectangle tab(int left, int top, int imageWidth) {
        // Compact 9x9 can leave just seven pixels at either edge. The first hotbar
        // slot starts at (39,188), leaving a clear strip to its left in both packs.
        if (imageWidth == ExtremeCraftLayout.COMPACT.width && left < 20) {
            return new ScreenRectangle(0, top + 185, 20, 24);
        }
        return new ScreenRectangle(left - 20, Math.max(0, top), 20, 24);
    }

    static TierFeedLayout centered(int width, int height, int slots, Bar bar) {
        int side = (int) Math.sqrt(slots);
        int edge = side * CELL;
        int w = bar == Bar.MAIN && side < 9 ? 132 + 4 * side : 192;
        int h = edge + 60;
        var panel = new ScreenRectangle((width - w) / 2, (height - h) / 2, w, h);
        var grid = new ScreenRectangle((width - edge) / 2, (height - edge) / 2, edge, edge);
        return new TierFeedLayout(panel, grid, side, bar);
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
        if (selected < 0) return side * side / 2;
        int col = Math.max(0, Math.min(side - 1, selected % side + dx));
        int row = Math.max(0, Math.min(side - 1, selected / side + dy));
        return row * side + col;
    }

    private ScreenRectangle footer(int offset, int width) {
        return new ScreenRectangle(panel.left() + 8 + offset, grid.bottom() + 6, width, 18);
    }

    ScreenRectangle quantity() {
        return footer(18, 22);
    }

    ScreenRectangle question() {
        return footer(52, 102);
    }

    ScreenRectangle control(TierFeedAction action) {
        return switch (action) {
            case BACK -> new ScreenRectangle(panel.left() + 8, panel.top() + 6, 20, 18);
            case TOGGLE -> new ScreenRectangle(panel.right() - 42, panel.top() + 6, 34, 18);
            case APPLY -> footer(0, panel.width() - 44);
            case MORE -> footer(panel.width() - 40, 24);
            case MINUS_ONE -> footer(0, 18);
            case PLUS_ONE -> footer(40, 18);
            case ONE -> footer(62, 26);
            case FREE -> footer(90, 30);
            case BLOCK -> footer(122, 34);
            case REMEMBER -> footer(0, 56);
            case ALL_ONE -> footer(58, 54);
            case CLEAR -> footer(114, 42);
            case CLOSE -> footer(158, 18);
            // All three initiating buttons end at or before offset 156, including the widest table.
            case CANCEL -> footer(0, 48);
            case CONFIRM -> footer(158, 18);
        };
    }
}
