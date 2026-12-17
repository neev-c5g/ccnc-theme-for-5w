package kr.blackr.split.core;

/** Independent rail control while the stock split panel remains open. */
public final class PanelRailState {
    private int splitState=-1;
    private boolean panelRailOpen;

    /** Unknown state must not change the last confirmed user choice. */
    public void onSplitState(int next) {
        if ((next!=0 && next!=1) || next==splitState) return;
        splitState=next;
        // Opening a new split session starts with its configured rail visible.
        panelRailOpen=next==1;
    }

    public void togglePanelRail() {
        if (splitState==1) panelRailOpen=!panelRailOpen;
    }

    public boolean showPanelRail(boolean available) {
        return available && splitState==1 && panelRailOpen;
    }
}
