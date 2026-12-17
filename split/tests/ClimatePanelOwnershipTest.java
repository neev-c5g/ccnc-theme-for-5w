import kr.blackr.split.core.ClimatePanelOwnership;

public final class ClimatePanelOwnershipTest {
    private static void check(boolean value) {
        if (!value) throw new AssertionError();
    }

    public static void main(String[] args) {
        ClimatePanelOwnership state = new ClimatePanelOwnership();
        // Dispatch was complete despite the stock ACTION_UP returning false.
        // Ownership begins only after the observed closed-to-open transition.
        state.openingDispatched(10);
        check(!state.observeOpening(20, 0, false, true));
        check(!state.ownsPanel());
        check(state.observeOpening(30, 1, false, true));
        check(state.ownsPanel());
        state.release();

        // Close can arrive before the panel finishes opening.
        state.openingDispatched(100);
        long early = state.requestClose(110, true, false);
        check(state.finishClose(early, 120));
        check(state.observeOpening(130, 1, false, false));
        check(state.shouldClose(130, 1, false));
        state.release();

        // A user input, phone priority, unknown state or timeout invalidates
        // attribution: a later open must remain untouched.
        state.openingDispatched(300); state.cancelPendingOpening();
        check(!state.observeOpening(310, 1, false, false));
        state.openingDispatched(400);
        check(!state.observeOpening(410, 1, true, false));
        state.openingDispatched(500);
        check(!state.observeOpening(510, -1, false, false));
        state.openingDispatched(600);
        check(!state.observeOpening(2101, 1, false, false));
        check(!state.ownsPanel());

        state.popupClosed(100);
        check(!state.shouldClose(100, 1, false)); // A previously open widget stays open.

        state.openedForPopup(1000);
        state.popupClosed(1050);
        check(!state.shouldClose(1100, 0, false)); // The stock open is still pending.
        check(state.shouldClose(1200, 1, false));
        check(state.shouldClose(1300, 1, false)); // A failed dispatch can be retried.
        state.release();
        check(!state.shouldClose(1400, 1, false));

        state.openedForPopup(2000);
        state.popupClosed(2100);
        state.keepForNewPopup();
        check(!state.shouldClose(2200, 1, false));
        state.popupClosed(2250);
        check(!state.shouldClose(2300, 1, true));
        check(!state.ownsPanel()); // A phone call takes priority.

        state.openedForPopup(3000);
        state.popupClosed(3100);
        state.popupClosed(7900); // Repeated detach must not extend the deadline.
        check(!state.shouldClose(8001, 1, false));
        check(!state.ownsPanel());

        // The caller records closing before starting animation; if the end callback
        // is lost, the timeout claims the same token and completes cleanup once.
        state.openedForPopup(20000);
        long first=state.requestClose(20100,true,true);
        check(!state.shouldClose(20350,1,false)); // completion still pending
        check(state.finishClose(first,20400));     // fallback callback
        check(!state.finishClose(first,20401));   // delayed animation callback
        check(state.shouldClose(20400,1,false));
        state.release();

        // Popup reopened and closed again before the old callback: old finish
        // must not dismiss the new request or permit its panel restoration.
        state.openedForPopup(21000);
        long old=state.requestClose(21100,true,true);
        state.keepForNewPopup();
        long current=state.requestClose(21200,true,true);
        check(!state.finishClose(old,22000));
        check(!state.shouldClose(22000,1,false));
        check(state.finishClose(current,22000));
        check(state.shouldClose(22000,1,false));
        state.release();

        // A panel already open before the popup stays open after completion.
        long unowned=state.requestClose(23000,true,true);
        check(state.finishClose(unowned,23300));
        check(!state.shouldClose(24000,1,false));

        // A busy UI thread can run the fallback after the opening timeout.
        state.openedForPopup(25000);
        long delayed=state.requestClose(25100,true,true);
        check(state.finishClose(delayed,36000));
        check(state.shouldClose(36000,1,false));
        state.release();

        // The exit animation's completion may be lost on detach/cancel. A close
        // request must still restore the widget, but only after the exit delay.
        state.openedForPopup(10000);
        state.popupClosing(12000, true);
        check(!state.shouldClose(12249, 1, false));
        check(state.shouldClose(12250, 1, false)); // no animation callback
        state.release();

        // The widget was open before the popup: never close it.
        state.popupClosing(13000, true);
        check(!state.shouldClose(14000, 1, false));

        // A new popup supersedes the prior close before its timer expires.
        state.openedForPopup(15000);
        state.popupClosing(15100, true);
        state.keepForNewPopup();
        check(!state.shouldClose(16000, 1, false));
        state.popupClosing(16100, false);
        check(state.shouldClose(16100, 1, false));
        check(!state.shouldClose(16100, 1, true));
        check(!state.ownsPanel());
    }
}
