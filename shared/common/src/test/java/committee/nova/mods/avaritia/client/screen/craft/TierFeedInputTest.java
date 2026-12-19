package committee.nova.mods.avaritia.client.screen.craft;

import com.mojang.blaze3d.platform.InputConstants;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static committee.nova.mods.avaritia.client.screen.craft.TierFeedAction.*;
import static org.junit.jupiter.api.Assertions.*;

class TierFeedInputTest {
    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

    @Test
    void sendOneSelectionPerEditIncludingConsecutiveEditsOfTheSameCell() {
        var sent = new ArrayList<Integer>();
        FREE.send(0, false, sent::add);
        BLOCK.send(8, true, sent::add);
        MINUS_ONE.send(24, true, sent::add);
        PLUS_ONE.send(48, true, sent::add);
        MINUS_EIGHT.send(40, true, sent::add);
        PLUS_EIGHT.send(40, true, sent::add);
        ONE.send(80, false, sent::add);
        assertEquals(List.of(0, 86, 8, 87, 24, 88, 48, 89, 40, 90, 40, 91, 80, 92), sent);
    }

    @Test
    void globalButtonsDoNotSelectAndBackDoesNotSend() {
        var sent = new ArrayList<Integer>();
        TOGGLE.send(80, false, sent::add);
        TOGGLE.send(0, true, sent::add);
        REMEMBER.send(0, false, sent::add);
        ALL_ONE.send(0, false, sent::add);
        CLEAR.send(80, true, sent::add);
        BACK.send(80, false, sent::add);
        assertEquals(List.of(81, 82, 83, 84, 85), sent);
    }

    @Test
    void keepTheReleaseInItsOriginatingViewEvenAfterBackOrResize() {
        var input = new TierFeedInput();
        assertTrue(input.tablePress(LEFT, true));
        assertTrue(input.canOpen());
        assertTrue(input.release(LEFT));
        input.pagePress(RIGHT);
        input.pagePress(LEFT);
        // Back on press, then drag and release over a real slot on the table.
        assertTrue(input.owns(LEFT));
        assertTrue(input.release(LEFT));
        assertTrue(input.owns(RIGHT));
        assertTrue(input.release(RIGHT));
        assertFalse(input.tablePress(LEFT, false));
        assertFalse(input.owns(LEFT));
        assertFalse(input.release(LEFT));
        // A fresh click also recovers if the application lost the old release.
        input.pagePress(LEFT);
        assertFalse(input.tablePress(LEFT, false));
        assertFalse(input.release(LEFT));
    }

    @Test
    void aNativeDragMustFinishBeforeTheTabCanOpen() {
        var input = new TierFeedInput();
        assertFalse(input.tablePress(RIGHT, false));
        assertTrue(input.tablePress(LEFT, true));
        assertFalse(input.canOpen());
        assertTrue(input.release(LEFT));
        assertFalse(input.canOpen());
        assertFalse(input.release(RIGHT));
        assertTrue(input.canOpen());
        assertFalse(input.tableKey(InputConstants.KEY_SPACE, false, () -> fail("slot activation")));
        assertFalse(input.canOpen());
        assertTrue(input.tableKey(InputConstants.KEY_SPACE, true, () -> fail("repeated key after focus change")));
        assertFalse(input.keyUp(InputConstants.KEY_SPACE));
        assertTrue(input.canOpen());
    }

    @Test
    void repeatedKeysAndReleasesCannotActivateTheOtherView() {
        var input = new TierFeedInput();
        var opens = new ArrayList<Integer>();
        for (int key : new int[]{InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER, InputConstants.KEY_SPACE}) {
            assertTrue(input.tableKey(key, true, () -> opens.add(key)));
            assertFalse(input.keyDown(key));
            assertTrue(input.keyUp(key));
            assertTrue(input.keyDown(key));
            assertTrue(input.tableKey(key, true, () -> fail("reopened after Back")));
            assertTrue(input.keyUp(key));
        }
        assertEquals(List.of(InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER, InputConstants.KEY_SPACE), opens);
        for (int key : new int[]{InputConstants.KEY_ESCAPE, InputConstants.KEY_TAB, InputConstants.KEY_Q}) {
            assertTrue(input.keyDown(key));
            assertTrue(input.tableKey(key, false, () -> fail("held page key")));
            assertTrue(input.keyUp(key));
            assertFalse(input.tableKey(key, false, () -> fail("fresh key belongs to table")));
        }
    }
}
