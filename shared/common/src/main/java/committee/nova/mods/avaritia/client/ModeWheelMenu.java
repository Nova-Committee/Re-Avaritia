package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import committee.nova.mods.avaritia.common.mode.ModeWheelMath;

import java.util.ArrayList;
import java.util.List;

/** One hand's open page. Only a leaf can produce a server selection. */
final class ModeWheelMenu {
    record Entry(ModeWheelCatalog.ModeGroup source, int offset, int index) {
        String group() { return source.id(); }
        boolean submenu() { return index < 0; }
        String mode() { return source.modes().get(index); }

        String current(boolean[] saved) {
            for (int i = 0; i < source.modes().size(); i++) {
                if (saved[offset + i]) return source.modes().get(i);
            }
            return null;
        }
    }

    enum Action { NONE, PAGE, CANCEL, SELECT }

    private final List<Entry> root;
    private List<Entry> page;
    private ModeWheelSurface surface;
    private boolean pressed;
    private boolean returning;
    private boolean waitForMove;
    private double x, y, anchorX, anchorY;
    private boolean center;
    private int hit = -1;

    ModeWheelMenu(ModeWheelCatalog.ItemSpec item) {
        List<Entry> entries = new ArrayList<>();
        int offset = 0;
        for (var group : item.groups()) {
            if (item.groups().size() == 1 || group.id().equals("clock")) {
                entries.addAll(choices(group, offset));
            } else {
                entries.add(new Entry(group, offset, -1));
            }
            offset += group.modes().size();
        }
        root = page = List.copyOf(entries);
    }

    private static List<Entry> choices(ModeWheelCatalog.ModeGroup group, int offset) {
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < group.modes().size(); i++) entries.add(new Entry(group, offset, i));
        return List.copyOf(entries);
    }

    ModeWheelSurface surface() {
        if (surface == null) surface = new ModeWheelSurface(size());
        return surface;
    }

    boolean nested() { return page != root; }
    int size() { return page.size(); }
    Entry entry(int index) { return page.get(index); }
    int selected() { return waitForMove ? -1 : hit; }

    boolean[] active(boolean[] saved) {
        boolean[] result = new boolean[size()];
        for (int i = 0; i < size(); i++) {
            Entry entry = entry(i);
            result[i] = !entry.submenu() && saved[entry.offset + entry.index];
        }
        return result;
    }

    int point(double x, double y, ModeWheelMath.Layout layout) {
        this.x = x;
        this.y = y;
        if (Math.hypot(x - anchorX, y - anchorY) > 1.0) waitForMove = false;
        center = Math.hypot(x - layout.centerX(), y - layout.centerY()) < layout.innerRadius();
        hit = ModeWheelMath.sector(x, y, layout.centerX(), layout.centerY(), size(),
                layout.innerRadius(), layout.outerRadius(), layout.gapRadians());
        return selected();
    }

    void press() { pressed = true; }

    void newKeyPress() {
        waitForMove = false;
        returning = false;
    }

    Action activate(boolean click) {
        // A click started on this page owns the release, even if G was released mid-click.
        if (click) {
            if (!pressed) return Action.NONE;
            pressed = false;
            waitForMove = false;
        } else if (pressed || waitForMove || returning) {
            returning = false;
            return Action.NONE;
        }
        if (hit < 0) {
            if (!click || !center || !nested()) return Action.CANCEL;
            page = root;
            returning = true;
        } else {
            Entry entry = entry(hit);
            if (!entry.submenu()) return Action.SELECT;
            page = choices(entry.source, entry.offset);
            returning = false;
        }
        // A replacement page must start flat, even when it has the same number of sectors.
        surface = null;
        // The same physical point may name a different mode on the new page.
        anchorX = x;
        anchorY = y;
        waitForMove = true;
        hit = -1;
        return Action.PAGE;
    }
}
