package dev.neev.ccnc_media;

/** Runs on the JVM against android.jar stubs only where no Android call is made. */
public final class UiStyleTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    public static void main(String[] a){
        check(UiStyle.CCNC_RADIUS==10f && UiStyle.PLEOS_RADIUS==24f,"panel radii");
        check(UiStyle.PLEOS_VOLUME_RADIUS==32f,"volume radius");
        check(UiStyle.CCNC_SMALL==10f && UiStyle.PLEOS_SMALL==14f,"small radii");
        check(UiStyle.parse(null),"missing reply is Pleos (default)");
        check(UiStyle.parseDrawer(null),"drawer default Pleos");
        check(AppSlotSheet.pages(0)==1 && AppSlotSheet.pages(10)==1 && AppSlotSheet.pages(11)==2 && AppSlotSheet.pages(20)==2 && AppSlotSheet.pages(21)==3,"page count");
        check(UiStyle.parseMode(null)==UiStyle.MODE_AUTO,"missing mode is auto");
        check(UiStyle.applyMode(0x11,UiStyle.MODE_AUTO)==0x11,"auto keeps day");
        check(UiStyle.applyMode(0x11,UiStyle.MODE_BLACK)==0x21,"black forces night");
        check(UiStyle.applyMode(0x21,UiStyle.MODE_WHITE)==0x11,"white forces day");
        check(UiStyle.applyMode(0x23,UiStyle.MODE_WHITE)==0x13,"type bits kept");
        java.util.List<String> keys=java.util.Arrays.asList("a","b","c","d");
        check(AppSlotSheet.applyOrder(keys,null).toString().equals("[0, 1, 2, 3]"),"default order");
        check(AppSlotSheet.applyOrder(keys,"c\nx\na").toString().equals("[2, 0, 1, 3]"),"saved order, unknown dropped, new appended");
        java.util.List<Integer> order=AppSlotSheet.applyOrder(keys,null);AppSlotSheet.move(order,0,3);
        check(order.toString().equals("[1, 2, 3, 0]"),"move forward");
        AppSlotSheet.move(order,3,1);check(order.toString().equals("[1, 0, 2, 3]"),"move back");
        check(AppSlotSheet.serialize(order,keys).equals("b\na\nc\nd"),"serialize");
        check(UiStyle.pleosColor(0xff24282d,true)==0xff313236,"volume dark card");
        check(UiStyle.pleosColor(0xff45545f,false)==0xfff0f0f3,"volume white card");
        check(UiStyle.pleosColor(0xfff1f5f8,false)==0xff141414,"ink on white");
        check(UiStyle.pleosColor(0xff63d6f6,true)==0xff35a8ed,"accent");
        check(UiStyle.pleosColor(0xff123456,true)==0xff123456,"other colors kept");
        System.out.println("UiStyleTest ok");
        // NavResume: stale render mode after voice recognition
        String vr="12-16 17:10:17.370  2734  4294 I ExSL    : [4294][mBool SessionInteraction::upda: 1591] SystemApp Changed Navi to System. Keep Navi's Scene[Map_Normal]";
        String toVr="12-16 17:10:17.370  2734  4294 I ExSL    : [4294][mBool SessionInteraction::upda: 1553] top app updated: change app. screen(1), prev(3), cur(7)";
        String back="12-16 17:10:24.920  2734  4294 I ExSL    : [4294][mBool SessionInteraction::upda: 1553] top app updated: change app. screen(1), prev(0), cur(3)";
        long base=NavResume.time("12-16 17:10:00.000",System.currentTimeMillis());
        check(NavResume.decide(1,base),"mode 1 is the map");
        check(!NavResume.decide(4,base+17000),"VR mode hides");
        NavResume.line(vr,2734,base+17400);NavResume.line(toVr,2734,base+17400);
        check(!NavResume.decide(4,base+20000),"VR on top hides");
        NavResume.line(back,9999,base+25000);
        check(!NavResume.decide(4,base+25000),"other pid ignored");
        NavResume.line(back,2734,base+25000);
        check(NavResume.decide(4,base+25200),"stale mode after VR shows the bar");
        check(!NavResume.decide(6,base+30000),"a later mode change hides again");
        check(NavResume.decide(1,base+31000),"map again");
        check(!NavResume.decide(6,base+32000),"menu after map hides");
        NavResume.line(vr.replace("Map_Normal","Search_Main"),2734,base+33000);NavResume.line(toVr,2734,base+33000);NavResume.line(back,2734,base+34000);
        check(!NavResume.decide(6,base+35000),"not from the map: stays hidden");
    }
}
