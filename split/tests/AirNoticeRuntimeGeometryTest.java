package kr.blackr.split.hook;

import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import splitbar.ThemeModStatusReader;

/** Exercises the actual 2-argument hook entry, async snapshot, and layout transitions. */
public final class AirNoticeRuntimeGeometryTest {
    /** The card is its own window now: position and size are read from the attached window. */
    static final class Wm implements WindowManager {
        View current;WindowManager.LayoutParams params;
        @Override public void addView(View view,android.view.ViewGroup.LayoutParams p){current=view;params=(WindowManager.LayoutParams)p;}
        @Override public void removeViewImmediate(View view){if(current==view){current=null;params=null;}}
    }
    static final Wm wm=new Wm();
    static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    static Bundle config(boolean rounded,boolean keep,boolean active){Bundle b=new Bundle();b.putBoolean("rounded_panel",rounded);b.putBoolean("keep_bottom_bar",keep);b.putBoolean("active",active);return b;}
    static boolean waitFor(AirCleaningNotice notice,FrameLayout window,FrameLayout host,int rail,int left,int top,int right,int bottom)throws Exception{
        long end=java.lang.System.currentTimeMillis()+1500;
        while(java.lang.System.currentTimeMillis()<end){
            notice.update(window,rail);WindowManager.LayoutParams p=wm.params;
            if(wm.current!=null && p!=null && p.x==1280+left && p.y==top && p.width==right-left && p.height==bottom-top)return true;
            Thread.sleep(5);
        }return false;
    }
    static void waitForStock(AirCleaningNotice notice,FrameLayout window,FrameLayout host,int rail)throws Exception{
        long end=java.lang.System.currentTimeMillis()+1500;
        while(java.lang.System.currentTimeMillis()<end){notice.update(window,rail);if(wm.current==null)return;Thread.sleep(5);}
        throw new AssertionError("unknown state must fall back");
    }
    public static void main(String[] ignored)throws Exception{
        SystemClock.now=1000;Context c=new Context();c.setWindowForTest(wm);FrameLayout window=new FrameLayout(c),host=new FrameLayout(c),stock=new FrameLayout(c);
        window.layout(0,0,644,720);window.setLayoutParams(new WindowManager.LayoutParams(644,720,2046,1276,0));
        host.layout(0,0,640,720);host.setRectOriginForTest(4,0);window.addView(host);
        stock.setId(c.getResources().getIdentifier("ui_climate_aircleaning_osd_system_ly","id","com.mobis.splitscreen.right"));
        TextView label=new TextView(c);label.setText("notice");stock.addView(label);host.addView(stock);
        c.getContentResolver().snapshot=config(true,true,true);Settings.System.splitState=0;ThemeModStatusReader.state=ThemeModStatusReader.State.ENABLED;
        FrameLayout rail=new FrameLayout(c);rail.layout(0,0,76,720);StockPanelEntry.rail=rail;
        AirCleaningNotice notice=new AirCleaningNotice();
        check(waitFor(notice,window,host,76,24,26,540,182),"closed panel geometry with rail");
        check(c.getContentResolver().callThread!=Thread.currentThread(),"config provider read must not block UI thread");
        rail.setAttachedForTest(false);notice.update(window,76);check(wm.current==null,"unattached rail leaves stock visible");
        rail.setAttachedForTest(true);check(waitFor(notice,window,host,76,24,26,540,182),"attached rail can show");
        window.setLayoutParams(new WindowManager.LayoutParams(644,720,2046,0,0));notice.update(window,76);
        check(wm.current==null,"unrecognized OSD window position leaves stock visible");
        window.setLayoutParams(new WindowManager.LayoutParams(644,720,2046,1276,0));
        check(waitFor(notice,window,host,76,24,26,540,182),"recognized OSD window can show");
        notice.update(window,0);check(wm.current==null,"rail width mismatch leaves stock visible");
        StockPanelEntry.rail=null;
        check(waitFor(notice,window,host,0,24,26,616,182),"closed panel geometry without rail");
        StockPanelEntry.rail=rail;
        FrameLayout splitRoot=new FrameLayout(c);splitRoot.layout(0,0,644,720);
        splitRoot.setLayoutParams(new WindowManager.LayoutParams(644,720,2045,1276,0));StockPanelEntry.root=splitRoot;Settings.System.splitState=1;
        check(waitFor(notice,window,host,76,24,26,540,182),"open panel uses actual 720px height");
        splitRoot.layout(0,0,644,635);
        check(waitFor(notice,window,host,76,24,26,540,182),"open panel uses actual 635px height");
        splitRoot.setLayoutParams(new WindowManager.LayoutParams(644,720,2045,0,0));
        waitForStock(notice,window,host,76);
        splitRoot.setLayoutParams(new WindowManager.LayoutParams(644,720,2045,1276,0));
        c.getContentResolver().snapshot=config(false,true,true);SystemClock.now+=1001;
        check(waitFor(notice,window,host,76,12,10,552,166),"rounded-off panel uses full area");
        Settings.System.splitState=0;ThemeModStatusReader.state=ThemeModStatusReader.State.UNKNOWN;
        c.getContentResolver().snapshot=config(false,true,true);SystemClock.now+=1001;
        // The previous snapshot can be used until the new worker result arrives.
        long end=java.lang.System.currentTimeMillis()+1500;
        while(java.lang.System.currentTimeMillis()<end){notice.update(window,76);if(wm.current==null)break;Thread.sleep(5);}
        check(wm.current==null,"unknown theme must show stock");
        notice.update(null,0);System.out.println("AirNoticeRuntimeGeometryTest passed");
    }
}
