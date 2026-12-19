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
        FREE.send(0, false, false, sent::add);
        BLOCK.send(8, true, true, sent::add);
        MINUS_ONE.send(24, true, false, sent::add);
        PLUS_ONE.send(48, true, false, sent::add);
        MINUS_ONE.send(40, true, true, sent::add);
        PLUS_ONE.send(40, true, true, sent::add);
        ONE.send(80, false, false, sent::add);
        ONE.send(-1, false, true, sent::add);
        FREE.send(81, false, false, sent::add);
        assertEquals(List.of(0, 86, 8, 87, 24, 88, 48, 89, 40, 90, 40, 91, 80, 92), sent);
    }

    @Test
    void globalButtonsDoNotSelectAndBackDoesNotSend() {
        var sent = new ArrayList<Integer>();
        TOGGLE.send(80, false, false, sent::add);
        TOGGLE.send(0, true, false, sent::add);
        REMEMBER.send(0, false, true, sent::add);
        ALL_ONE.send(0, false, false, sent::add);
        CLEAR.send(80, true, false, sent::add);
        APPLY.send(80, true, true, sent::add);
        for (var local : List.of(BACK, MORE, CLOSE, CONFIRM, CANCEL)) local.send(80, false, false, sent::add);
        assertEquals(List.of(81, 82, 83, 84, 85, 94), sent);
    }

    @Test
    void theFirstPatternIsOneRequestAndTheLastMaterialCanDisappearBeforeDispatch() {
        var input = new TierFeedInput();
        var fresh = new TierFeedInput.Grid(true, false, false);
        var empty = new TierFeedInput.Grid(false, false, false);
        var saved = new TierFeedInput.Grid(false, true, true);
        assertEquals(-1, input.selected());
        assertEquals(List.of(APPLY, MORE, BACK, TOGGLE), input.bar().actions);
        assertFalse(input.active(APPLY, empty));
        assertNull(input.request(APPLY, saved));
        assertNull(input.pending());
        assertFalse(input.active(CLEAR, saved));
        assertTrue(input.active(APPLY, fresh));
        var sent = new ArrayList<Integer>();
        input.request(APPLY, fresh).send(input.selected(), false, false, sent::add);
        assertEquals(List.of(94), sent);
        assertNull(input.pending());
        assertNull(input.request(MORE, fresh));
        assertTrue(input.active(REMEMBER, fresh));
        assertFalse(input.active(REMEMBER, empty));
        assertNull(input.request(REMEMBER, saved));
        assertEquals(ALL_ONE, input.request(ALL_ONE, saved));
        assertEquals(TierFeedInput.Bar.MAIN, input.bar());
    }

    @Test
    void independentSelectionsReplaceMoreAndNeverEnableHiddenActions() {
        var a = new TierFeedInput();
        var b = new TierFeedInput();
        var grid = new TierFeedInput.Grid(true, true, true);
        assertNull(a.request(MORE, grid));
        assertEquals(TierFeedInput.Bar.EXTRA, a.bar());
        assertNull(a.request(ONE, grid));
        a.select(0);
        b.select(80);
        assertEquals(TierFeedInput.Bar.EDIT, a.bar());
        assertNull(a.request(MORE, grid));
        assertNull(a.request(CLEAR, grid));
        assertEquals(ONE, a.request(ONE, grid));
        assertEquals(0, a.selected());
        assertEquals(80, b.selected());
        assertNull(a.request(CLOSE, grid));
        assertEquals(-1, a.selected());
        assertFalse(a.dismiss());
        assertTrue(b.dismiss());
        assertEquals(-1, b.selected());
    }

    @Test
    void aSecondPressOnTheInitiatorCannotConfirmOrReplaceThePendingAction() {
        var grid = new TierFeedInput.Grid(true, true, false);
        for (var action : List.of(APPLY, REMEMBER, CLEAR)) {
            var input = new TierFeedInput();
            if (action != APPLY) input.request(MORE, grid);
            assertNull(input.request(action, grid));
            assertEquals(action, input.pending());
            assertEquals(CANCEL, input.bar().actions.get(0));
            assertNull(input.request(action, grid));
            assertNull(input.request(TOGGLE, grid));
            input.select(4);
            assertEquals(-1, input.selected());
            assertEquals(action, input.pending());
            assertNull(input.request(CANCEL, grid));
            assertEquals(action == APPLY ? TierFeedInput.Bar.MAIN : TierFeedInput.Bar.EXTRA, input.bar());
            assertNull(input.request(action, grid));
            assertNull(input.request(BACK, grid));
            assertNull(input.pending());
            assertNull(input.request(action, grid));
            assertEquals(action, input.request(CONFIRM, grid));
            assertNull(input.request(CONFIRM, grid));
            assertEquals(TierFeedInput.Bar.MAIN, input.bar());
        }
    }

    @Test
    void heldActivationKeysCannotConfirmEvenIfFocusMovesToTheCheckmark() {
        var custom = new TierFeedInput.Grid(true, true, true);
        var empty = new TierFeedInput.Grid(false, true, true);
        for (int key : new int[]{InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER, InputConstants.KEY_SPACE}) {
            assertTrue(TierFeedInput.activates(key));
            for (var action : List.of(APPLY, REMEMBER, CLEAR)) {
                var input = new TierFeedInput();
                if (action != APPLY) input.request(MORE, custom);
                assertTrue(input.keyDown(key));
                assertNull(input.request(action, custom));
                assertFalse(input.keyDown(key));
                assertEquals(action, input.pending());
                if (action != CLEAR) {
                    assertFalse(input.active(CONFIRM, empty));
                    assertNull(input.request(CONFIRM, empty));
                }
                assertTrue(input.keyUp(key));
                assertTrue(input.keyDown(key));
                assertEquals(action, input.request(CONFIRM, custom));
                assertFalse(input.keyDown(key));
            }
        }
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
