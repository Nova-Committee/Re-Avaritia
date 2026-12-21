package committee.nova.mods.avaritia.common.mode;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModeWheelInteractionTest {
    @Test
    void glfwAndSdlButtonsHaveTheSameMeaning() {
        for (int[] pair : new int[][]{{0, 1}, {1, 3}}) {
            assertEquals(ModeWheelInteraction.MOUSE_LEFT, ModeWheelInteraction.mouseButton(pair[0], pair[0], pair[1]));
            assertEquals(ModeWheelInteraction.MOUSE_RIGHT, ModeWheelInteraction.mouseButton(pair[1], pair[0], pair[1]));
            assertEquals(-1, ModeWheelInteraction.mouseButton(2, pair[0], pair[1]));
        }
    }

    @Test
    void closedWheelLeavesMouseUseToTheGameRegardlessOfAvailableHands() {
        var wheel = new ModeWheelInteraction();
        for (boolean available : new boolean[]{false, true}) {
            for (int button : new int[]{ModeWheelInteraction.MOUSE_LEFT, ModeWheelInteraction.MOUSE_RIGHT, -1}) {
                for (int action : new int[]{ModeWheelInteraction.MOUSE_PRESS, ModeWheelInteraction.MOUSE_RELEASE}) {
                    var event = wheel.onMouseButton(button, action, available);
                    assertFalse(event.consumed() || event.confirm() || event.switchHand() || event.noAvailableMode());
                    assertFalse(wheel.isVisible());
                }
            }
        }
        assertEquals(ModeWheelInteraction.KeyAction.OPEN, wheel.sampleKey(true, true));
        assertTrue(wheel.beginOpen(true));
        assertTrue(wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT, ModeWheelInteraction.MOUSE_PRESS, true).switchHand());
        wheel.beginCancel();
        assertTrue(wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT, ModeWheelInteraction.MOUSE_RELEASE, true).consumed());
        wheel.advance(100);
        wheel.finishClose();
        assertFalse(wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT, ModeWheelInteraction.MOUSE_PRESS, true).consumed());
    }

    @Test
    void useTapBetweenTicksIsDiscardedWithoutChangingHandOrConsumingTheNextPress() {
        var wheel = new ModeWheelInteraction();
        String key = "key.keyboard.f8";
        assertFalse(wheel.onUseKey(key, false, true));
        assertFalse(wheel.blocksUse(key));
        wheel.beginOpen(true);
        assertTrue(wheel.onUseKey(key, false, true));
        assertFalse(wheel.onUseKey(key, true, true));
        assertEquals(ModeWheelInteraction.Phase.OPENING, wheel.phase());
        assertTrue(wheel.blocksUse(key));
        assertTrue(wheel.onMouseButton(1, 1, true).switchHand());
        assertFalse(wheel.onMouseButton(1, 1, true).switchHand());
        wheel.onEscape();
        wheel.finishClose();
        assertFalse(wheel.blocksUse(key));
        assertFalse(wheel.onUseKey(key, false, true));
    }

    @Test
    void heldUseSurvivesBothClosingPathsAndRepeatsUntilReleaseEvenBetweenTicks() {
        for (boolean confirm : new boolean[]{false, true}) {
            var wheel = new ModeWheelInteraction();
            String key = "key.keyboard.v";
            wheel.beginOpen(true);
            wheel.advance(120);
            assertTrue(wheel.onUseKey(key, false, true));
            if (confirm) wheel.beginConfirm();
            else wheel.beginCancel();
            assertTrue(wheel.blocksUse(key));
            wheel.advance(120);
            wheel.finishClose();
            assertTrue(wheel.blocksUse(key));
            assertTrue(wheel.onUseKey(key, false, true));
            assertTrue(wheel.blocksUse(key));
            assertFalse(wheel.onUseKey(key, true, true));
            assertFalse(wheel.onUseKey(key, false, true));
            assertFalse(wheel.blocksUse(key));
        }
    }

    @Test
    void firstUseDuringFadeIsCapturedButChangingTheBindingCannotLeaveItStuck() {
        var wheel = new ModeWheelInteraction();
        wheel.beginOpen(true);
        wheel.beginCancel();
        assertTrue(wheel.onUseKey("key.keyboard.f8", false, true));
        wheel.finishClose();
        assertTrue(wheel.blocksUse("key.keyboard.f8"));
        assertFalse(wheel.blocksUse("key.mouse.right"));
        assertFalse(wheel.blocksUse("key.keyboard.f8"));
    }

    @Test
    void syntheticUseReleaseWhileUnfocusedCannotAuthorizeAnotherUse() {
        var wheel = new ModeWheelInteraction();
        String key = "key.keyboard.f8";
        wheel.beginOpen(true);
        wheel.onUseKey(key, false, true);
        wheel.loseFocus(true);
        wheel.finishClose();
        wheel.onUseKey(key, true, false);
        assertTrue(wheel.blocksUse(key));
        assertTrue(wheel.onUseKey(key, false, true));
        wheel.onUseKey(key, true, true);
        assertFalse(wheel.blocksUse(key));
    }

    @Test
    void focusResetMayReleaseUseBeforeTheWindowLossCallback() {
        var wheel = new ModeWheelInteraction();
        String key = "key.keyboard.f8";
        wheel.beginOpen(true);
        wheel.onUseKey(key, false, true);
        // SDL can dispatch its reset while the game still considers the window active.
        wheel.onUseKey(key, true, false);
        wheel.loseFocus(true);
        wheel.finishClose();
        wheel.resumeKey(true);
        assertTrue(wheel.blocksUse(key));
        assertTrue(wheel.onUseKey(key, false, true));
        wheel.resumeKey(false);
        assertTrue(wheel.blocksUse(key));
        wheel.onUseKey(key, true, true);
        assertFalse(wheel.onUseKey(key, false, true));
        assertFalse(wheel.blocksUse(key));
    }

    @Test
    void heldRightButtonDoesNotRepeatAndMissingHandShowsNotice() {
        ModeWheelInteraction wheel = new ModeWheelInteraction();
        assertTrue(wheel.beginOpen(true));
        wheel.advance(100.0D);

        ModeWheelInteraction.Event first = wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT,
                ModeWheelInteraction.MOUSE_PRESS, false);
        assertTrue(first.consumed());
        assertTrue(first.noAvailableMode());
        assertTrue(wheel.hasNoAvailableModeNotice());

        ModeWheelInteraction.Event repeat = wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT,
                ModeWheelInteraction.MOUSE_PRESS, true);
        assertTrue(repeat.consumed());
        assertFalse(repeat.switchHand());

        wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT, ModeWheelInteraction.MOUSE_RELEASE, true);
        ModeWheelInteraction.Event second = wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT,
                ModeWheelInteraction.MOUSE_PRESS, true);
        assertTrue(second.consumed());
        assertTrue(second.switchHand());
    }

    @Test
    void escapeBetweenTicksCancelsBeforeReleaseAndConsumesNoNormalMenuKey() {
        ModeWheelInteraction wheel = new ModeWheelInteraction();
        assertFalse(wheel.onEscape());
        assertEquals(ModeWheelInteraction.KeyAction.OPEN, wheel.sampleKey(true, true));
        assertTrue(wheel.beginOpen(true));
        wheel.advance(110);
        assertTrue(wheel.onEscape());
        assertEquals(ModeWheelInteraction.KeyAction.NONE, wheel.sampleKey(false, true));
        assertEquals(ModeWheelInteraction.Phase.CANCELLING, wheel.phase());
        assertFalse(wheel.onMouseButton(ModeWheelInteraction.MOUSE_LEFT, ModeWheelInteraction.MOUSE_RELEASE, true).confirm());
        wheel.advance(100);
        assertTrue(wheel.isFinished());
        wheel.finishClose();
        assertFalse(wheel.onEscape());
        assertEquals(ModeWheelInteraction.KeyAction.OPEN, wheel.sampleKey(true, true));
        assertTrue(wheel.beginOpen(true));
        assertEquals(ModeWheelInteraction.KeyAction.CONFIRM, wheel.sampleKey(false, true));
    }

    @Test
    void holdingTheOpeningKeyThroughEscapeAndFadeCannotReopenOrConfirm() {
        ModeWheelInteraction wheel = new ModeWheelInteraction();
        wheel.sampleKey(true, true);
        wheel.beginOpen(true);
        wheel.beginHandSwitch();
        assertTrue(wheel.onEscape());
        wheel.advance(100);
        wheel.finishClose();
        assertEquals(ModeWheelInteraction.KeyAction.NONE, wheel.sampleKey(true, true));
        assertEquals(ModeWheelInteraction.KeyAction.NONE, wheel.sampleKey(false, true));
        assertEquals(ModeWheelInteraction.KeyAction.OPEN, wheel.sampleKey(true, true));
    }

    @Test
    void focusLossDiscardsSyntheticReleaseAndRepeatUntilActualRelease() {
        var wheel = new ModeWheelInteraction();
        wheel.sampleKey(true, true);
        wheel.beginOpen(true);
        wheel.beginHandSwitch();
        wheel.loseFocus(true);
        assertFalse(wheel.isInteractive());
        wheel.finishClose();
        assertEquals(ModeWheelInteraction.KeyAction.NONE, wheel.sampleKey(false, false));
        wheel.resumeKey(true);
        assertTrue(wheel.takeMouseRestore());
        assertFalse(wheel.takeMouseRestore());
        for (boolean mapping : new boolean[]{false, false, true, true, true, false}) {
            assertEquals(ModeWheelInteraction.KeyAction.NONE, wheel.sampleKey(mapping, true));
            assertFalse(wheel.onMouseButton(0, 0, true).confirm());
        }
        wheel.resumeKey(false);
        assertEquals(ModeWheelInteraction.KeyAction.NONE, wheel.sampleKey(false, true));
        assertEquals(ModeWheelInteraction.KeyAction.OPEN, wheel.sampleKey(true, true));
        assertTrue(wheel.beginOpen(true));
        assertEquals(ModeWheelInteraction.KeyAction.CONFIRM, wheel.sampleKey(false, true));
    }

    @Test
    void releaseInOtherWindowAllowsFirstRealPressEvenBetweenTicks() {
        var wheel = new ModeWheelInteraction();
        wheel.sampleKey(true, true);
        wheel.beginOpen(true);
        wheel.loseFocus(false);
        wheel.finishClose();
        assertTrue(wheel.waitingForRelease());
        wheel.resumeKey(true);
        wheel.loseFocus(false);
        assertTrue(wheel.waitingForRelease());
        wheel.resumeKey(false);
        assertEquals(ModeWheelInteraction.KeyAction.OPEN, wheel.sampleKey(true, true));
    }

    @Test
    void focusLossInClickOnlySubmenuAllowsTheNextPress() {
        var wheel = new ModeWheelInteraction();
        wheel.loseFocus(false);
        assertFalse(wheel.takeMouseRestore());
        assertEquals(ModeWheelInteraction.KeyAction.OPEN, wheel.sampleKey(true, true));
        assertTrue(wheel.beginOpen(true));
        assertEquals(ModeWheelInteraction.KeyAction.CONFIRM, wheel.sampleKey(false, true));
        wheel.loseFocus(false);
        wheel.finishClose();
        assertFalse(wheel.waitingForRelease());
        assertTrue(wheel.takeMouseRestore());
        assertEquals(ModeWheelInteraction.KeyAction.OPEN, wheel.sampleKey(true, true));
    }

    @Test
    void losingContextWinsOverReleaseOnTheSameTick() {
        ModeWheelInteraction wheel = new ModeWheelInteraction();
        wheel.sampleKey(true, true);
        wheel.beginOpen(true);
        assertEquals(ModeWheelInteraction.KeyAction.NONE, wheel.sampleKey(false, false));
        assertEquals(ModeWheelInteraction.Phase.CANCELLING, wheel.phase());
        assertFalse(wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT, ModeWheelInteraction.MOUSE_PRESS, true).switchHand());
    }

    @Test
    void leftReleaseStillAllowsCentreHitToCancel() {
        ModeWheelInteraction wheel = new ModeWheelInteraction();
        wheel.sampleKey(true, true);
        wheel.beginOpen(true);
        assertTrue(wheel.onMouseButton(ModeWheelInteraction.MOUSE_LEFT, ModeWheelInteraction.MOUSE_RELEASE, true).confirm());
        wheel.beginCancel();
        assertEquals(ModeWheelInteraction.Phase.CANCELLING, wheel.phase());
        assertEquals(ModeWheelInteraction.KeyAction.NONE, wheel.sampleKey(false, true));
    }

    @Test
    void closingPhasesRemainVisibleThenClearAnimationState() {
        ModeWheelInteraction wheel = new ModeWheelInteraction();
        assertTrue(wheel.beginOpen(true));
        wheel.advance(100.0D);
        wheel.beginConfirm();
        assertTrue(wheel.isVisible());
        assertTrue(wheel.isClosing());
        assertEquals(1.0D, wheel.overlayOpacity(), 0.0001D);
        wheel.advance(10.0D);
        assertTrue(wheel.overlayOpacity() < 1.0D);
        wheel.advance(100.0D);
        assertTrue(wheel.isFinished());
        wheel.finishClose();
        assertEquals(ModeWheelInteraction.Phase.CLOSED, wheel.phase());
        assertFalse(wheel.isVisible());
        assertEquals(1.0D, wheel.wheelScale(), 0.0001D);
        assertFalse(wheel.hasNoAvailableModeNotice());
    }
}
