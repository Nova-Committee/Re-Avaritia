package committee.nova.mods.avaritia.client.screen.craft;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.HashSet;
import java.util.Set;

/** Shared only by the two views of one menu. A resize does not transfer a held input to another view. */
final class TierFeedInput {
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
