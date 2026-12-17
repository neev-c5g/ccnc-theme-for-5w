package kr.blackr.split.compass;

import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import kr.blackr.split.stock.StockCard;
import kr.blackr.split.stock.StockCardService;

/**
 * "나침반" page like the stock split compass: heading from the car's GPS (bearing while moving),
 * plus altitude. GPS is used only while the page is on screen.
 */
public final class CompassWidgetService extends StockCardService {
    private Location last;
    private final LocationListener listener=new LocationListener(){
        public void onLocationChanged(Location l){if(l!=null){if(!l.hasBearing()&&last!=null&&last.hasBearing()&&l.getSpeed()<1f)l.setBearing(last.getBearing());last=l;target=l.hasBearing()?l.getBearing():-1;ui.removeCallbacks(glide);ui.post(glide);}}
        public void onStatusChanged(String p,int s,Bundle e){}public void onProviderEnabled(String p){}public void onProviderDisabled(String p){}
    };
    @Override protected String kind(){return "compass";}
    /**
     * the user 2026-12-16: the compass must follow the car at once. Every GPS fix is taken (no minimum time)
     * and the dial glides to it at 10 frames a second instead of jumping every 2° / 5 s.
     */
    private float target=-1,shown=-1;private long infoAt;
    private final Runnable glide=new Runnable(){public void run(){
        if(target<0){if(shown>=0||android.os.SystemClock.elapsedRealtime()-infoAt>3000){shown=-1;infoAt=android.os.SystemClock.elapsedRealtime();refresh();}return;}
        if(shown<0)shown=target;
        float d=((target-shown)%360+540)%360-180;
        boolean moving=Math.abs(d)>0.6f;
        shown=moving?(shown+d*0.45f+360)%360:target;
        refresh();infoAt=android.os.SystemClock.elapsedRealtime();
        if(moving)ui.postDelayed(this,100);
    }};
    @Override protected int screens(Bundle ignored){return 3;}
    @Override protected void onStartFeed(){
        try{LocationManager m=(LocationManager)getSystemService(Context.LOCATION_SERVICE);
            last=m.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            m.requestLocationUpdates(LocationManager.GPS_PROVIDER,0,0,listener,ui.getLooper());
        }catch(RuntimeException failure){android.util.Log.w("CustomSplitStock","compass gps unavailable: "+failure);}
    }
    @Override protected void onStopFeed(){ui.removeCallbacks(glide);try{((LocationManager)getSystemService(Context.LOCATION_SERVICE)).removeUpdates(listener);}catch(RuntimeException ignored){}}
    @Override protected long refreshEveryMs(){return 0;}
    /** Rose plus heading and position (the user 2026-12-16: not text only). Falls back to the plain card. */
    @Override protected android.widget.RemoteViews render(){
        int layout=id("widget_compass","layout"),root=id("cp_root","id"),title=id("cp_title","id"),dial=id("cp_dial","id"),
                dir=id("cp_dir","id"),deg=id("cp_deg","id"),info=id("cp_info","id"),
                prev=id("cp_prev","id"),next=id("cp_next","id"),dots=id("cp_dots","id");
        if(layout==0||root==0||title==0||dial==0||dir==0||deg==0||info==0)return super.render();
        Location l=last;boolean heading=l!=null&&l.hasBearing()&&shown>=0;
        int bearing=heading?Math.round(shown)%360:-1;
        int look=screen()%3;
        android.widget.RemoteViews v=new android.widget.RemoteViews(getPackageName(),layout);
        v.setInt(root,"setBackgroundColor",palette.background);
        v.setTextColor(title,palette.foreground);v.setTextColor(dir,palette.foreground);v.setTextColor(deg,muted());v.setTextColor(info,muted());
        v.setTextViewText(title,"나침반");
        // Three looks, swiped sideways like the stock compass (the user 2026-12-16): rose, heading tape, arrow.
        float exact=heading?shown:-1;
        v.setImageViewBitmap(dial,look==1?CompassDial.tape(300,exact,palette.foreground,muted(),0xffe5534b)
                :look==2?CompassDial.arrow(300,exact,palette.foreground,muted(),0xffe5534b)
                :CompassDial.draw(300,exact,palette.foreground,muted(),0xffe5534b));
        if(prev!=0&&next!=0&&dots!=0){
            StringBuilder marks=new StringBuilder();for(int i=0;i<3;i++)marks.append(i==look?"●":"○").append(i<2?" ":"");
            v.setTextViewText(dots,marks.toString());
            v.setTextColor(prev,muted());v.setTextColor(next,muted());v.setTextColor(dots,muted());
            v.setOnClickPendingIntent(prev,move(-1));v.setOnClickPendingIntent(next,move(1));
        }
        v.setTextViewText(dir,heading?CompassText.direction(bearing):"");
        v.setViewVisibility(dir,heading?android.view.View.VISIBLE:android.view.View.GONE);
        v.setTextViewText(deg,heading?bearing+"°":l==null?"GPS 신호를 기다리는 중이에요.":"움직이기 시작하면 방향을 보여줘요.");
        StringBuilder text=new StringBuilder();
        if(l!=null && l.hasAltitude())text.append("고도 ").append(Math.round(l.getAltitude())).append(" m");
        if(l!=null){if(text.length()>0)text.append("  ·  ");text.append(String.format(java.util.Locale.US,"%.4f, %.4f",l.getLatitude(),l.getLongitude()));}
        v.setTextViewText(info,text.toString());
        return v;
    }
    @Override protected StockCard card(Bundle ignored,long ageMs){
        StockCard c=new StockCard();c.title="나침반";
        Location l=last;
        if(l!=null && l.hasBearing()){int deg=Math.round(l.getBearing())%360;c.big=CompassText.direction(deg);c.bigUnit=deg+"°";}
        else if(l!=null)c.sub="움직이기 시작하면 방향을 보여줘요.";
        if(l!=null && l.hasAltitude())c.row("고도",Math.round(l.getAltitude())+" m");
        if(l!=null)c.row("위도 / 경도",String.format(java.util.Locale.US,"%.4f / %.4f",l.getLatitude(),l.getLongitude()));
        c.empty="GPS 신호를 기다리는 중이에요.";
        return c;
    }
}
