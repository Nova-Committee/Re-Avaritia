package committee.nova.mods.avaritia.common.mode;

/**
 * Pure mode-wheel lifecycle and animation state shared by every client target.
 * Mouse actions use GLFW semantics: press is 1 and release is 0.
 */
public final class ModeWheelInteraction {
    public enum Phase {
        CLOSED,
        OPENING,
        OPEN,
        HAND_SWITCH,
        CONFIRMING,
        CANCELLING
    }

    public record Event(boolean consumed, boolean confirm, boolean switchHand, boolean noAvailableMode) {
        private static final Event IDLE = new Event(false, false, false, false);
        private static final Event CONSUMED = new Event(true, false, false, false);
    }

    public static final int MOUSE_PRESS = 1;
    public static final int MOUSE_RELEASE = 0;
    public static final int MOUSE_LEFT = 0;
    public static final int MOUSE_RIGHT = 1;

    /** GLFW numbers the left/right buttons 0/1, SDL uses 1/3. Other buttons remain consumed while visible. */
    public static int mouseButton(int button, int left, int right) {
        if (button == left) return MOUSE_LEFT;
        if (button == right) return MOUSE_RIGHT;
        return -1;
    }

    private static final double OPEN_DURATION_MS = 100.0D;
    private static final double HAND_SWITCH_DURATION_MS = 120.0D;
    private static final double CONFIRM_DURATION_MS = 110.0D;
    private static final double CANCEL_DURATION_MS = 90.0D;
    private static final double HOVER_DURATION_MS = 70.0D;
    private static final double NOTICE_DURATION_MS = 1200.0D;

    private Phase phase = Phase.CLOSED;
    private double phaseElapsedMs;
    private double hoverElapsedMs;
    private double noticeRemainingMs;
    private boolean rightHeld;
    // Preserve this edge across the closing animation until the opening key is actually released.
    private boolean keyHeld;
    private boolean waitForRelease;
    private boolean restoreMouse;
    // Unlike rightHeld, ownership of a keyboard use press survives the closing animation and mouse recapture.
    private String capturedUse;

    public enum KeyAction { NONE, OPEN, REARM, CONFIRM }

    public void loseFocus(boolean down) {
        waitForRelease |= keyHeld || down;
        keyHeld = false;
        restoreMouse |= isVisible();
        beginCancel();
    }

    public boolean waitingForRelease() {
        return waitForRelease;
    }

    public void resumeKey(boolean stillHeld) {
        waitForRelease &= stillHeld;
    }

    public boolean takeMouseRestore() {
        boolean restore = restoreMouse;
        restoreMouse = false;
        return restore;
    }

    public KeyAction sampleKey(boolean down, boolean validContext) {
        if (waitForRelease) return KeyAction.NONE;
        boolean previous = keyHeld;
        keyHeld = down;
        if (!validContext) {
            beginCancel();
            return KeyAction.NONE;
        }
        if (down && !previous && !isVisible()) return KeyAction.OPEN;
        if (down && !previous && isInteractive()) return KeyAction.REARM;
        if (!down && previous && isInteractive()) return KeyAction.CONFIRM;
        return KeyAction.NONE;
    }

    /** Called only for the configured use key. Return true to discard its queued press or repeat. */
    public boolean onUseKey(String binding, boolean released, boolean focused) {
        if (released) {
            if (focused) capturedUse = null;
            return false;
        }
        if (isVisible()) capturedUse = binding;
        return capturedUse(binding);
    }

    public boolean capturedUse(String binding) {
        if (!binding.equals(capturedUse)) capturedUse = null;
        return capturedUse != null;
    }

    public boolean blocksUse(String binding) {
        return isVisible() || capturedUse(binding);
    }

    public boolean onEscape() {
        if (!isVisible()) return false;
        beginCancel();
        return true;
    }

    public Phase phase() {
        return phase;
    }

    public boolean isVisible() {
        return phase != Phase.CLOSED;
    }

    public boolean isInteractive() {
        return phase == Phase.OPENING || phase == Phase.OPEN || phase == Phase.HAND_SWITCH;
    }

    public boolean isClosing() {
        return phase == Phase.CONFIRMING || phase == Phase.CANCELLING;
    }

    public boolean isFinished() {
        return isClosing() && phaseElapsedMs >= phaseDurationMs();
    }

    public boolean hasNoAvailableModeNotice() {
        return noticeRemainingMs > 0.0D;
    }

    public boolean beginOpen(boolean available) {
        if (!available || isVisible()) return false;
        phase = Phase.OPENING;
        phaseElapsedMs = 0.0D;
        hoverElapsedMs = 0.0D;
        noticeRemainingMs = 0.0D;
        rightHeld = false;
        return true;
    }

    public Event onMouseButton(int button, int action, boolean oppositeAvailable) {
        if (!isVisible()) return Event.IDLE;
        if (button == MOUSE_RIGHT) {
            if (action == MOUSE_RELEASE) rightHeld = false;
            if (action != MOUSE_PRESS || rightHeld || !isInteractive()) return Event.CONSUMED;
            rightHeld = true;
            if (oppositeAvailable) beginHandSwitch();
            else showNoAvailableModeNotice();
            return new Event(true, false, oppositeAvailable, !oppositeAvailable);
        }
        if (button == MOUSE_LEFT && action == MOUSE_RELEASE && isInteractive()) {
            // The client rechecks the hit and context before committing or cancelling.
            return new Event(true, true, false, false);
        }
        return Event.CONSUMED;
    }

    public void beginConfirm() {
        if (!isInteractive()) return;
        phase = Phase.CONFIRMING;
        phaseElapsedMs = 0.0D;
    }

    public void beginCancel() {
        if (!isVisible() || isClosing()) return;
        phase = Phase.CANCELLING;
        phaseElapsedMs = 0.0D;
    }

    public void selectionChanged() {
        hoverElapsedMs = 0.0D;
    }

    public void beginHandSwitch() {
        if (!isInteractive()) return;
        phase = Phase.HAND_SWITCH;
        phaseElapsedMs = 0.0D;
        hoverElapsedMs = 0.0D;
    }

    public void showNoAvailableModeNotice() {
        if (isVisible()) noticeRemainingMs = NOTICE_DURATION_MS;
    }

    public void advance(double deltaMs) {
        if (!isVisible()) return;
        double delta = Math.max(0.0D, Math.min(250.0D, deltaMs));
        if (noticeRemainingMs > 0.0D) noticeRemainingMs = Math.max(0.0D, noticeRemainingMs - delta);
        hoverElapsedMs = Math.min(HOVER_DURATION_MS, hoverElapsedMs + delta);
        phaseElapsedMs += delta;
        if (phase == Phase.OPENING && phaseElapsedMs >= OPEN_DURATION_MS) {
            phase = Phase.OPEN;
            phaseElapsedMs = 0.0D;
        } else if (phase == Phase.HAND_SWITCH && phaseElapsedMs >= HAND_SWITCH_DURATION_MS) {
            phase = Phase.OPEN;
            phaseElapsedMs = 0.0D;
        }
    }

    public double wheelScale() {
        if (phase == Phase.OPENING) return 0.94D + 0.06D * easeOut(progress(OPEN_DURATION_MS));
        if (phase == Phase.CANCELLING) return 1.0D - 0.03D * easeOut(progress(CANCEL_DURATION_MS));
        if (phase == Phase.CONFIRMING) return 1.0D + 0.025D * pulse(progress(CONFIRM_DURATION_MS));
        return 1.0D;
    }

    public double overlayOpacity() {
        if (phase == Phase.OPENING) return easeOut(progress(OPEN_DURATION_MS));
        if (phase == Phase.CONFIRMING) return 1.0D - progress(CONFIRM_DURATION_MS);
        if (phase == Phase.CANCELLING) return 1.0D - progress(CANCEL_DURATION_MS);
        return 1.0D;
    }

    public double hoverScale() {
        return 1.0D + 0.03D * easeOut(hoverElapsedMs / HOVER_DURATION_MS);
    }

    public double handTransitionOpacity() {
        return phase == Phase.HAND_SWITCH ? easeOut(progress(HAND_SWITCH_DURATION_MS)) : 1.0D;
    }

    public double handTransitionOffset() {
        return phase == Phase.HAND_SWITCH ? 4.0D * (1.0D - easeOut(progress(HAND_SWITCH_DURATION_MS))) : 0.0D;
    }

    public double confirmPulse() {
        return phase == Phase.CONFIRMING ? pulse(progress(CONFIRM_DURATION_MS)) : 0.0D;
    }

    public void finishClose() {
        phase = Phase.CLOSED;
        phaseElapsedMs = 0.0D;
        hoverElapsedMs = 0.0D;
        noticeRemainingMs = 0.0D;
        rightHeld = false;
    }

    private double phaseDurationMs() {
        return phase == Phase.CONFIRMING ? CONFIRM_DURATION_MS : CANCEL_DURATION_MS;
    }

    private double progress(double durationMs) {
        return Math.max(0.0D, Math.min(1.0D, phaseElapsedMs / durationMs));
    }

    private static double easeOut(double value) {
        double clamped = Math.max(0.0D, Math.min(1.0D, value));
        return 1.0D - (1.0D - clamped) * (1.0D - clamped);
    }

    private static double pulse(double value) {
        double clamped = Math.max(0.0D, Math.min(1.0D, value));
        return Math.sin(clamped * Math.PI);
    }
}
