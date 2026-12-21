package committee.nova.mods.avaritia.common.mode;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModeWheelInteractionTest {
    @Test
    void shiftRightStartupConsumesOnlyTheOpeningPress() {
        ModeWheelInteraction wheel = new ModeWheelInteraction();

        assertTrue(wheel.beginOpen(true, true));
        assertTrue(wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT,
                ModeWheelInteraction.MOUSE_RELEASE, true).consumed());
        wheel.advance(100.0D);
        assertEquals(ModeWheelInteraction.Phase.OPEN, wheel.phase());

        ModeWheelInteraction.Event switchEvent = wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT,
                ModeWheelInteraction.MOUSE_PRESS, true);
        assertTrue(switchEvent.consumed());
        assertTrue(switchEvent.switchHand());
        assertFalse(switchEvent.opened());
    }

    @Test
    void heldRightButtonDoesNotRepeatAndMissingHandShowsNotice() {
        ModeWheelInteraction wheel = new ModeWheelInteraction();
        assertTrue(wheel.beginOpen(true, false));
        wheel.advance(100.0D);

        ModeWheelInteraction.Event first = wheel.onMouseButton(ModeWheelInteraction.MOUSE_RIGHT,
                ModeWheelInteraction.MOUSE_PRESS, false);
        assertTrue(first.consumed());
        assertTrue(first.noAvailableMode());
        assertTrue(wheel.hasNoAvailableModeNotice());

        ModeWheelInteraction.Event repeat = wheel.onMouseButton(ModeWheelInteraction.MOUSE_PRESS,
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
    void closingPhasesRemainVisibleThenClearAnimationState() {
        ModeWheelInteraction wheel = new ModeWheelInteraction();
        assertTrue(wheel.beginOpen(true, false));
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
