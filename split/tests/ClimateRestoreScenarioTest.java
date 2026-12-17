package kr.blackr.split.core;

/** Cross-check the two production state objects without Android or the vehicle. */
public final class ClimateRestoreScenarioTest {
    private static void check(boolean x) { if (!x) throw new AssertionError(); }
    public static void main(String[] args) {
        ClimatePanelOwnership panel=new ClimatePanelOwnership();
        ClimateRailRestore rail=new ClimateRailRestore();
        // Opening from closed with an already visible independent rail.
        long token=rail.capture(1000,0,true);
        panel.openingDispatched(1000);
        check(panel.observeOpening(1050,1,false,true)); rail.openedOwned(token);
        rail.closeRequested(token,1100);
        long close=panel.requestClose(1100,true,true);
        check(!panel.shouldClose(1350,1,false));
        check(panel.finishClose(close,1400)); check(panel.shouldClose(1400,1,false));
        panel.release();
        check(Boolean.TRUE.equals(rail.observe(token,1450,0,false)));

        // Closed before the asynchronous opening was observed.
        token=rail.capture(2000,0,false); panel.openingDispatched(2000);
        rail.closeRequested(token,2010); close=panel.requestClose(2010,true,false);
        check(panel.finishClose(close,2020));
        check(panel.observeOpening(2030,1,false,false)); rail.openedOwned(token);
        check(panel.shouldClose(2030,1,false)); panel.release();
        check(Boolean.FALSE.equals(rail.observe(token,2050,0,false)));

        // A panel already open has no temporary owner. Both its page and its
        // independently chosen rail visibility must survive the popup.
        PanelRailState panelRail=new PanelRailState();
        panelRail.onSplitState(1);
        panelRail.togglePanelRail();
        check(!panelRail.showPanelRail(true));
        close=panel.requestClose(2500,true,true);
        check(panel.finishClose(close,2800));
        panelRail.onSplitState(1);
        check(!panel.shouldClose(2800,1,false));
        check(!panelRail.showPanelRail(true));
        panelRail.togglePanelRail();
        close=panel.requestClose(2850,true,false);
        check(panel.finishClose(close,2851));
        panelRail.onSplitState(1);
        check(!panel.shouldClose(2851,1,false));
        check(panelRail.showPanelRail(true));

        // A phone or competing input cancels the entire restoration.
        token=rail.capture(3000,0,true); panel.openingDispatched(3000);
        panel.release(); rail.cancel();
        check(!panel.observeOpening(3010,1,true,false));
        check(rail.observe(token,3020,0,true)==null);
        System.out.println("ClimateRestoreScenarioTest passed");
    }
}
