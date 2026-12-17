package kr.blackr.split.core;

/** Tracks a panel opened for a temporary climate popup until it can be restored. */
public final class ClimatePanelOwnership {
    private static final long OPEN_TIMEOUT_MS = 5000;
    private boolean owned;
    private boolean closing;
    private long deadline, closeNotBefore;
    private long closeGeneration;
    private boolean completionPending;
    private boolean openingPending;
    private long openingDeadline, openingStarted;
    private static final long OPEN_CONFIRM_MS = 1500;

    /** A complete synthetic gesture was dispatched while the panel was closed.
     * A false touch return does not mean the stock handler ignored the gesture. */
    public void openingDispatched(long now) {
        openingPending = true;
        openingStarted = now;
        openingDeadline = now + OPEN_CONFIRM_MS;
    }

    /** Confirm the observed transition only while this request remains exclusive.
     * The caller must cancel on known competing inputs or priority changes. */
    public boolean observeOpening(long now, int panelState, boolean priority, boolean popupWanted) {
        if (!openingPending) return false;
        if (priority || now < openingStarted || now > openingDeadline || (panelState != 0 && panelState != 1)) {
            openingPending = false;
            return false;
        }
        if (panelState == 0) return false;
        openingPending = false;
        openedForPopup(now);
        if (!popupWanted) popupClosing(now, false);
        return true;
    }

    /** A competing user action means the opening can no longer be attributed. */
    public void cancelPendingOpening() { openingPending = false; }
    public boolean openingPending() { return openingPending; }

    public void openedForPopup(long now) {
        owned = true;
        closing = false;
        closeNotBefore = 0;
        deadline = now + OPEN_TIMEOUT_MS;
    }

    public void keepForNewPopup() {
        closing = false;
        closeNotBefore = 0;
        completionPending = false;
        closeGeneration++;
    }

    /** Create a distinct completion token before starting the asynchronous exit. */
    public long requestClose(long now, boolean restorePanel, boolean animated) {
        if (restorePanel) popupClosing(now, animated); else release();
        completionPending = true;
        return ++closeGeneration;
    }

    /** The animator and its timeout may both complete; only the first is valid. */
    public boolean finishClose(long token, long now) {
        if (!completionPending || token != closeGeneration) return false;
        completionPending = false;
        // A delayed main thread may run both the animation and fallback late.
        // Give the actual completed close time to restore the owned panel.
        if (closing && now >= 0) deadline = Math.max(deadline, now + 1000);
        return true;
    }

    public void popupClosed(long now) {
        popupClosing(now, false);
    }

    /** Record a close request before an exit animator can be cancelled. */
    public void popupClosing(long now, boolean animated) {
        if (owned && !closing) {
            closing = true;
            closeNotBefore = now + (animated ? 250 : 0);
            deadline = Math.max(deadline, closeNotBefore + 1000);
        }
    }

    public boolean shouldClose(long now, int panelState, boolean phonePriority) {
        if (phonePriority) {
            release();
            return false;
        }
        if (!closing || completionPending) return false;
        if (now > deadline) {
            release();
            return false;
        }
        return now >= closeNotBefore && panelState == 1;
    }

    public boolean ownsPanel() { return owned; }

    public void release() {
        owned = false;
        closing = false;
        openingPending = false;
        deadline = 0;
        closeNotBefore = 0;
    }
}
