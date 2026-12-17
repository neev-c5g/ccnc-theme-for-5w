package kr.blackr.split.core;

/** The panel and its climate rail must be independently controllable. */
public final class PanelRailStateTest {
    private static void check(boolean value) { if (!value) throw new AssertionError(); }

    public static void main(String[] args) {
        PanelRailState state=new PanelRailState();
        check(!state.showPanelRail(true));
        state.onSplitState(1);
        check(state.showPanelRail(true));
        state.togglePanelRail();
        check(!state.showPanelRail(true));
        // Repeated scans and unknown status must not undo a manual close.
        state.onSplitState(1);
        state.onSplitState(-1);
        check(!state.showPanelRail(true));
        state.togglePanelRail();
        check(state.showPanelRail(true));
        check(!state.showPanelRail(false));
        check(state.showPanelRail(true));
        // A temporary overlay may hide the rail. Its availability must not
        // replace either the previously open or manually closed choice.
        check(!state.showPanelRail(false));
        check(state.showPanelRail(true));
        state.togglePanelRail();
        check(!state.showPanelRail(false));
        state.onSplitState(1);
        check(!state.showPanelRail(true));
        state.togglePanelRail();
        state.onSplitState(0);
        state.togglePanelRail();
        check(!state.showPanelRail(true));
        state.onSplitState(1);
        check(state.showPanelRail(true));
        System.out.println("PanelRailStateTest passed");
    }
}
