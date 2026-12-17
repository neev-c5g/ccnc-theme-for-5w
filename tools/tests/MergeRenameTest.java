public final class MergeRenameTest {
    private static void same(String actual,String expected){
        if(!expected.equals(actual))throw new AssertionError(actual+" != "+expected);
    }
    public static void main(String[] args){
        String[][] cases={
            {"Ldev/ev6/nowplaying/NavigationHooks;","Ldev/neev/ccnc_media/NavigationHooks;"},
            {"dev.ev6.nowplaying.MediaSocketServer","dev.neev.ccnc_media.MediaSocketServer"},
            {"ev6_navi_probe.activity.on_resume","neev_navi_probe.activity.on_resume"},
            {"ev6_media_probe.receiver.bluetooth","neev_media_probe.receiver.bluetooth"},
            {"ev6_bt_osd.controller.show","neev_bt_osd.controller.show"},
            {"ev6.ccnc_media.research.v1","neev.ccnc_media.research.v1"},
            {"EV6Overlay","NEEVOverlay"},
            {"EV6 Media Notice","NEEV Media Notice"},
            {"EV6_NP_NAV_","NEEV_NP_NAV_"},
            {"ev6-ccnc_media-prototype","neev-ccnc_media-prototype"},
            {"ev6-scroll-monitor","neev-scroll-monitor"},
            {"com.mobis.splitscreen.right","com.mobis.splitscreen.right"},
            {"Kia EV6","Kia EV6"}
        };
        for(String[] row:cases){same(Merge.rename(row[0]),row[1]);same(Merge.rename(row[1]),row[1]);}
        System.out.println("MergeRenameTest passed");
    }
}
