package kr.blackr.split.hook;

import java.util.Arrays;

public final class AirNoticeGeometryTest {
    private static void eq(int[] actual,int... expected){if(!Arrays.equals(actual,expected))throw new AssertionError(Arrays.toString(actual)+" != "+Arrays.toString(expected));}
    private static void bad(int[] actual){if(actual!=null)throw new AssertionError("uncertain geometry must fall back to stock");}
    public static void main(String[] args){
        eq(AirCleaningNotice.panelGeometry(640,720,76,635,true),12,12,552,623);
        eq(AirCleaningNotice.panelGeometry(640,720,0,635,true),12,12,628,623);
        eq(AirCleaningNotice.panelGeometry(640,720,76,720,true),12,12,552,708);
        eq(AirCleaningNotice.panelGeometry(640,720,0,720,true),12,12,628,708);
        eq(AirCleaningNotice.panelGeometry(640,720,76,635,false),0,0,564,635);
        eq(AirCleaningNotice.panelGeometry(640,720,0,720,false),0,0,640,720);
        bad(AirCleaningNotice.panelGeometry(644,720,0,635,true));
        bad(AirCleaningNotice.panelGeometry(640,720,40,635,true));
        bad(AirCleaningNotice.panelGeometry(640,720,0,-1,true));
        if(AirCleaningNotice.closedPanelHeight(false,true,true)!=-1
                ||AirCleaningNotice.closedPanelHeight(true,true,true)!=635
                ||AirCleaningNotice.closedPanelHeight(true,true,false)!=720
                ||AirCleaningNotice.closedPanelHeight(true,false,true)!=720)throw new AssertionError("closed panel height policy");
        System.out.println("AirNoticeGeometryTest passed");
    }
}
