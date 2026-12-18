package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Exercises the actual notice code against deterministic view/overlay test doubles. */
public final class AirCleaningNoticeTest {
    private static final class FailingHost extends FrameLayout {
        boolean fail,failBackground;
        FailingHost(Context c){super(c);}
        @Override public View findViewById(int id){if(fail)throw new IllegalStateException("window lookup failed");return super.findViewById(id);}
        @Override public void setBackground(Drawable value){super.setBackground(value);if(failBackground && value==null){failBackground=false;throw new IllegalStateException("background update failed");}}
    }
    /** The card now lives in its own window: the test window manager records what is attached. */
    private static final class Wm implements WindowManager {
        View current;
        @Override public void addView(View view,ViewGroup.LayoutParams p){current=view;}
        @Override public void removeViewImmediate(View view){if(current==view)current=null;}
    }
    private static View shown(Wm wm){return wm.current==null?null:((ViewGroup)wm.current).getChildAt(0);}
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void eq(float a,float b,String message){check(a==b,message+": "+a+" != "+b);}
    private static TextView text(Context c,String value){TextView t=new TextView(c);t.setText(value);return t;}
    private static FrameLayout root(Context c,ViewGroup host){
        FrameLayout window=new FrameLayout(c);window.layout(0,0,644,720);
        window.setLayoutParams(new WindowManager.LayoutParams(644,720,2046,1276,0));
        host.layout(0,0,640,720);host.setRectOriginForTest(4,0);window.addView(host);return window;
    }
    public static void main(String[] args){
        Context c=new Context();final Wm wm=new Wm();c.setWindowForTest(wm);FailingHost host=new FailingHost(c);FrameLayout stock=new FrameLayout(c);
        host.setId(c.getResources().getIdentifier("osd_view","id","com.mobis.splitscreen.right"));
        Drawable originalBackground=new Drawable(),animatedBackground=new Drawable();host.setBackground(originalBackground);
        stock.setId(c.getResources().getIdentifier("ui_climate_aircleaning_osd_system_ly","id","com.mobis.splitscreen.right"));
        TextView label=text(c,"공기청정 켜짐");stock.addView(label);host.addView(stock);
        FrameLayout window=root(c,host);
        AirCleaningNotice notice=new AirCleaningNotice();
        window.setAlpha(.7f);notice.update(window,0,635,true);
        View card=shown(wm);check(card!=null,"replacement created");
        LinearLayout layout=(LinearLayout)card;
        check(layout.getChildCount()==2,"banner has the air icon and a text column");
        android.view.ViewGroup column=(android.view.ViewGroup)layout.getChildAt(1);
        check(column.getChildAt(1) instanceof TextView,"OEM message remains a text view");
        TextView message=(TextView)column.getChildAt(1);
        check("공기청정 켜짐".contentEquals(message.getText()),"OEM notice text is preserved");
        check(message.textSize>=28f,"banner message size");
        eq(window.getAlpha(),.7f,"stock remains before replacement drawn");
        check(host.getBackground()==originalBackground,"OEM background retained until replacement is drawn");
        card.setShownOverrideForTest(false);card.drawForTest();notice.update(window,0,635,true);eq(window.getAlpha(),0,"drawn attached overlay suppresses stock even if isShown is false");
        check(host.getBackground()!=null,"dedicated OEM background suppressed");
        window.setAlpha(.4f);notice.update(window,0,635,true);eq(window.getAlpha(),0,"OEM animation alpha is suppressed again");
        host.setBackground(animatedBackground);notice.update(window,0,635,true);check(host.getBackground()!=null,"OEM animated background suppressed again");
        notice.update(null,0,635,true);eq(window.getAlpha(),.4f,"disabled or priority screen restores latest OEM alpha");
        check(host.getBackground()==animatedBackground,"priority screen restores latest OEM background");
        check(shown(wm)==null,"replacement removed on priority screen");
        notice.update(window,0,635,true);card=shown(wm);card.drawForTest();notice.update(window,0,635,true);
        label.setText("공기청정 꺼짐");notice.update(window,0,635,true);View other=shown(wm);
        check(other!=card && other!=null,"different message replaces the card");
        eq(window.getAlpha(),.4f,"different message leaves stock visible until new draw");
        other.drawForTest();notice.update(window,0,635,true);eq(window.getAlpha(),0,"new drawn card suppresses stock");
        other.setShown(false);notice.update(window,0,635,true);eq(window.getAlpha(),.4f,"hidden replacement restores stock");
        check(shown(wm)==null,"hidden replacement is removed to prevent duplication");
        other.setShown(true);notice.update(window,0,635,true);check(shown(wm)==null,"failed replacement does not reappear during same OSD");
        stock.setShown(false);notice.update(window,0,635,true);stock.setShown(true);notice.update(window,0,635,true);other=shown(wm);
        other.drawForTest();notice.update(window,0,635,true);eq(window.getAlpha(),0,"replacement resumes on a new OSD");
        host.fail=true;notice.update(window,0,635,true);
        eq(window.getAlpha(),.4f,"window lookup failure restores stock immediately");
        check(host.getBackground()==animatedBackground,"window lookup failure restores background");
        check(shown(wm)==null,"window lookup failure removes replacement");
        host.fail=false;notice.update(window,0,635,true);check(shown(wm)==null,"failed OSD stays on stock without repeatedly creating a card");
        stock.setShown(false);notice.update(window,0,635,true);stock.setShown(true);notice.update(window,0,635,true);other=shown(wm);
        other.drawForTest();notice.update(window,0,635,true);eq(window.getAlpha(),0,"replacement resumes after failure");
        check(other.delayed!=null,"visibility deadline is armed");other.delayed.run();
        check(shown(wm)==other,"visibility deadline preserves an acknowledged replacement");
        for(int scan=0;scan<30;scan++)notice.update(window,0,635,true);
        check(shown(wm)==other,"replacement stays until stock OSD disappears");
        eq(window.getAlpha(),0,"stock stays hidden for the entire stock OSD lifetime");
        stock.setShown(false);notice.update(window,0,635,true);
        eq(window.getAlpha(),.4f,"stock restored only after it is hidden");
        notice.update(window,0,635,true);check(shown(wm)==other,"exit animation survives subsequent scans");
        other.animator.finish();check(shown(wm)==null,"replacement removed after exit");
        stock.setShown(true);label.setText("공기청정 켜짐");notice.update(window,0,635,true);check(shown(wm)!=null,"new message after dismissal is handled");
        notice.update(null,0,635,true);
        check(shown(wm)==null,"priority or disabled clears replacement immediately");
        eq(window.getAlpha(),.4f,"priority or disabled restores stock immediately");
        check(host.getBackground()==animatedBackground,"final priority restores background");
        stock.setShown(false);notice.update(window,0,635,true);stock.setShown(true);
        notice.update(window,0,635,true);View transitioning=shown(wm);transitioning.drawForTest();notice.update(window,0,635,true);
        check(host.getBackground()!=null && window.getAlpha()==0f,"dedicated host hidden before a competing child arrives");
        // A second stock child means the parent is not exclusively an air-cleaning OSD.
        TextView sibling=text(c,"unrelated");host.addView(sibling);notice.update(window,0,635,true);
        eq(window.getAlpha(),.4f,"new sibling immediately restores stock");
        check(host.getBackground()==animatedBackground,"new sibling immediately restores background");
        check(shown(wm)==null,"shared host removes duplicate custom card");notice.update(window,0,635,true);
        check(shown(wm)==null,"shared host does not recreate the duplicate card");
        eq(window.getAlpha(),.4f,"shared parent leaves stock visible");
        check(host.getBackground()==animatedBackground,"shared parent background left intact");
        notice.update(null,0,635,true);
        FrameLayout deadlineHost=new FrameLayout(c),deadlineStock=new FrameLayout(c);
        deadlineHost.setId(c.getResources().getIdentifier("osd_view","id","com.mobis.splitscreen.right"));
        deadlineHost.setBackground(originalBackground);
        deadlineStock.setId(c.getResources().getIdentifier("ui_climate_aircleaning_osd_system_ly","id","com.mobis.splitscreen.right"));
        deadlineStock.addView(text(c,"notice"));deadlineHost.addView(deadlineStock);
        FrameLayout deadlineWindow=root(c,deadlineHost);
        AirCleaningNotice deadlineNotice=new AirCleaningNotice();deadlineNotice.update(deadlineWindow,0,635,true);
        View unconfirmed=shown(wm);check(unconfirmed!=null&&unconfirmed.delayed!=null,"unconfirmed card arms deadline");
        unconfirmed.delayed.run();check(shown(wm)==null,"unconfirmed card is removed at deadline");
        eq(deadlineWindow.getAlpha(),1,"unconfirmed card leaves stock visible");
        check(deadlineHost.getBackground()==originalBackground,"unconfirmed card leaves stock background");
        deadlineNotice.update(deadlineWindow,0,635,true);check(shown(wm)==null,"unconfirmed notice does not recreate a duplicate");
        deadlineStock.setShown(false);deadlineNotice.update(deadlineWindow,0,635,true);deadlineStock.setShown(true);deadlineNotice.update(deadlineWindow,0,635,true);
        check(shown(wm)!=null,"new notice can be retried after OEM dismissal");deadlineNotice.clear();
        AirCleaningNotice staleNotice=new AirCleaningNotice();staleNotice.update(deadlineWindow,0,635,true);
        View stale=shown(wm);stale.drawForTest();staleNotice.update(deadlineWindow,0,635,true);
        eq(deadlineWindow.getAlpha(),0,"fresh draw replaces stock");
        int beforeInvalidations=stale.invalidationsForTest();
        for(int frame=0;frame<4;frame++){
            SystemClock.now+=250;staleNotice.update(deadlineWindow,0,635,true);
            eq(deadlineWindow.getAlpha(),0,"regularly redrawn static notice keeps stock hidden");
            stale.drawForTest();
        }
        check(stale.invalidationsForTest()-beforeInvalidations==4,"one invalidate per 250ms scan while shown");
        SystemClock.now+=1201;staleNotice.update(deadlineWindow,0,635,true);
        eq(deadlineWindow.getAlpha(),1,"stale draw restores stock");
        check(deadlineHost.getBackground()==originalBackground && shown(wm)==null,"stale draw restores background and removes replacement");
        // An unexpected OEM window hierarchy must leave the stock OSD untouched.
        FrameLayout standalone=new FrameLayout(c);
        standalone.setId(c.getResources().getIdentifier("ui_climate_aircleaning_osd_system_ly","id","com.mobis.splitscreen.right"));
        label=text(c,"공기청정 켜짐");standalone.addView(label);
        AirCleaningNotice direct=new AirCleaningNotice();direct.update(standalone,0,635,true);
        check(shown(wm)==null && label.getAlpha()==1,"unknown window geometry stays stock");
        System.out.println("AirCleaningNotice tests passed");
    }
}
