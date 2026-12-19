package committee.nova.mods.avaritia.client.screen.craft;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static committee.nova.mods.avaritia.client.screen.craft.TierFeedAction.*;

/** Shared only by the two views of one menu. A resize does not transfer a held input to another view. */
final class TierFeedInput {
    /** Only the visible row participates in focus traversal. Cancellation precedes confirmation. */
    enum Bar {
        MAIN(APPLY, MORE, BACK, TOGGLE),
        EDIT(MINUS_ONE, PLUS_ONE, ONE, FREE, BLOCK, CLOSE, BACK, TOGGLE),
        EXTRA(REMEMBER, ALL_ONE, CLEAR, CLOSE, BACK, TOGGLE),
        REPLACE(CANCEL, CONFIRM, BACK, TOGGLE),
        RESET(CANCEL, CONFIRM, BACK, TOGGLE);

        final List<TierFeedAction> actions;

        Bar(TierFeedAction... actions) {
            this.actions = List.of(actions);
        }
    }

    record Grid(boolean hasMaterials, boolean configured, boolean enabled) { }

    private int selected = -1;
    private boolean extra;
    private TierFeedAction pending;

    int selected() { return selected; }
    TierFeedAction pending() { return pending; }

    Bar bar() {
        if (pending != null) return pending == CLEAR ? Bar.RESET : Bar.REPLACE;
        if (selected >= 0) return Bar.EDIT;
        return extra ? Bar.EXTRA : Bar.MAIN;
    }

    void select(int cell) {
        if (pending != null) return;
        selected = cell;
        extra = false;
    }

    void resetTools() {
        selected = -1;
        extra = false;
        pending = null;
    }

    boolean dismiss() {
        if (pending != null) pending = null;
        else if (bar() != Bar.MAIN) resetTools();
        else return false;
        return true;
    }

    boolean active(TierFeedAction action, Grid grid) {
        if (!bar().actions.contains(action)) return false;
        return switch (action) {
            case APPLY, REMEMBER -> grid.hasMaterials();
            case TOGGLE -> pending == null;
            case CLEAR -> grid.configured() || grid.enabled();
            case CONFIRM -> pending == CLEAR ? grid.configured() || grid.enabled() : grid.hasMaterials();
            default -> true;
        };
    }

    /** Resolve local actions before dispatch. Recheck against the current grid on the actual press. */
    TierFeedAction request(TierFeedAction action, Grid grid) {
        if (!active(action, grid)) return null;
        switch (action) {
            case MORE -> extra = true;
            case CLOSE, CANCEL -> dismiss();
            case BACK -> {
                if (pending != null) dismiss();
                else return BACK;
            }
            case CONFIRM -> {
                TierFeedAction confirmed = pending;
                resetTools();
                return confirmed;
            }
            case CLEAR -> pending = CLEAR;
            case APPLY, REMEMBER -> {
                if (grid.configured()) pending = action;
                else {
                    resetTools();
                    return action;
                }
            }
            case ALL_ONE -> {
                resetTools();
                return ALL_ONE;
            }
            default -> { return action; }
        }
        return null;
    }

    private int tableButtons;
    private int pageButtons;
    private final Set<Integer> pageKeys = new HashSet<>();
    private final Set<Integer> tableSelections = new HashSet<>();

    boolean tablePress(int button, boolean overTab) {
        release(button); // A fresh press also retires a release lost while unfocused.
        if (overTab) pagePress(button);
        else tableButtons |= 1 << button;
        return overTab;
    }

    // On 26.4 a keyboard activation can start a slot drag. If focus moves while
    // the key is down, the release must still go to the original view.
    boolean tableKey(int key, boolean tabFocused, Runnable open) {
        if (pageKeys.contains(key)) return true;
        if (!activates(key)) return false;
        if (!tabFocused) {
            tableSelections.add(key);
            return false;
        }
        if (!tableSelections.contains(key)) {
            pageKeys.add(key);
            if (canOpen()) open.run();
        }
        return true;
    }

    boolean canOpen() {
        return tableButtons == 0 && tableSelections.isEmpty();
    }

    void pagePress(int button) {
        pageButtons |= 1 << button;
    }

    boolean owns(int button) {
        return (pageButtons & 1 << button) != 0;
    }

    boolean release(int button) {
        boolean consumed = owns(button);
        pageButtons &= ~(1 << button);
        tableButtons &= ~(1 << button);
        return consumed;
    }

    static boolean activates(int key) {
        return key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_SPACE;
    }

    boolean keyDown(int key) {
        return pageKeys.add(key);
    }

    boolean keyUp(int key) {
        tableSelections.remove(key);
        return pageKeys.remove(key);
    }
}
