package dev.neev.ccnc_media;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.SystemClock;

/** Requests the same current-location and final-destination records used by stock voice navigation. */
final class RouteFeed {
    private static final String PREFIX = "com.hkmc.intent.action.";
    // The map window can detach during guidance. Keep the destination query on the
    // application context so a replacement window never owns a second polling loop.
    private static final class DestinationPoll implements Runnable {
        private static final DestinationPoll INSTANCE=new DestinationPoll();
        private final Handler handler=new Handler(android.os.Looper.getMainLooper());
        private Context app;
        private RouteProgress progress;
        private android.os.HandlerThread batteryThread;
        private volatile int routeBattery = -1;
        private final Runnable readRouteBattery = new Runnable() {
            @Override public void run() {
                final android.os.Looper owner = android.os.Looper.myLooper();
                final int value = ArrivalInfoReader.destinationBattery();
                handler.post(() -> {
                    if (batteryThread == null || batteryThread.getLooper() != owner) return;
                    routeBattery = value;
                    new Handler(owner).postDelayed(this, 1000);
                });
            }
        };

        void begin(Context context){
            if(app!=null)return;
            app=context.getApplicationContext();
            progress=new RouteProgress();
            progress.start();
            batteryThread = new android.os.HandlerThread("ccnc-route-battery");
            batteryThread.start();
            new Handler(batteryThread.getLooper()).post(readRouteBattery);
            run();
        }

        @Override public void run(){
            if(!GuidanceProxy.guiding()){
                progress.stop();
                progress=null;
                batteryThread.quit();
                batteryThread=null;
                routeBattery=-1;
                app=null;
                return;
            }
            request(app,"Destination");
            handler.postDelayed(this,1000);
        }
    }
    private final Activity activity;
    private final RouteBarView bar;
    private final AppSlot settings;
    private final Handler ui = new Handler();
    private boolean running;
    private boolean guiding;
    private long started, destinationAt, locationAt;
    private String location="", destination="", distance="", arrival="";
    private static final String PROGRESS="com.hkmc.telematics.gis.action.NAVI_GPS_CHANGED";
    private static final String GIS="com.hkmc.telematics.gis.extra.";
    private int meters=-1, gpsMinutes=-1;
    private long progressAt;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (!running) return;
            if (PROGRESS.equals(i.getAction())) {
                if (!guiding) return;
                // These unit codes were observed with metre and minute values on this vehicle.
                meters=i.getIntExtra(GIS+"DestDistanceType",-1)==2?i.getIntExtra(GIS+"DestDistance",-1):-1;
                gpsMinutes=i.getIntExtra(GIS+"DestRemainTimeType",-1)==1?i.getIntExtra(GIS+"DestRemainTime",-1):-1;
                progressAt=SystemClock.elapsedRealtime();
            } else if ((PREFIX+"Response_Info_CurrentLoc").equals(i.getAction())) {
                location = value(i,"address"); locationAt=SystemClock.elapsedRealtime();
            } else if (guiding && (PREFIX+"Response_Info_Destination").equals(i.getAction())) {
                destination=""; distance=""; arrival="";
                if (i.getIntExtra("has_dest",0)>0) {
                    destination=value(i,"poi"); if(destination.isEmpty()) destination=value(i,"address");
                    distance=value(i,"remain_dist"); arrival=value(i,"arrival_time");
                }
                destinationAt=SystemClock.elapsedRealtime();
            }
            render();
        }
    };
    RouteFeed(Activity a, RouteBarView b, AppSlot s){activity=a;bar=b;settings=s;}
    private static String value(Intent i,String key){
        Object v=i.getExtras()==null?null:i.getExtras().get(key);
        return v instanceof String?((String)v).trim():"";
    }
    void start(){
        if(running)return;
        IntentFilter f=new IntentFilter(PREFIX+"Response_Info_CurrentLoc");
        f.addAction(PREFIX+"Response_Info_Destination");
        f.addAction(PROGRESS);
        activity.registerReceiver(receiver,f);
        running=true;
        started=SystemClock.elapsedRealtime();
        tick.run();
    }
    void stop(){
        if(!running)return;
        activity.unregisterReceiver(receiver);ui.removeCallbacks(tick);running=false;
        guiding=false;progressAt=0;destination="";location="";arrival="";distance="";
    }
    void refreshSettings(){
        String target=settings.routeTarget();
        boolean media="미디어 재생·일시정지".equals(target);
        boolean pause=media && settings.isPlaying();
        bar.configure(settings.routePlacement(), media?(pause?9:8):"설정".equals(target)?10:7,media?(pause?"일시정지":"재생"):target);
    }
    private static void request(Context context,String record){
        context.sendBroadcast(new Intent(PREFIX+"Request_Info_"+record).setPackage("com.mnsoft.navi").addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY));
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(!running)return;
        boolean next=GuidanceProxy.guiding();
        if(guiding!=next){guiding=next;progressAt=0;
            destination="";arrival="";distance="";started=SystemClock.elapsedRealtime();}
        if(guiding)DestinationPoll.INSTANCE.begin(activity);
        if(bar.isShown()){
            refreshSettings();
            request(activity,"CurrentLoc");
            render();
        }
        ui.postDelayed(this,1000);
    }};
    private void render(){
        long now=SystemClock.elapsedRealtime();
        boolean fresh=RouteProgress.fresh(progressAt,now);
        RouteProgress progress=DestinationPoll.INSTANCE.progress;
        RouteProgress.Point point=progress==null?null:progress.current(now);
        // Discard a point from the previous path when recalculation changes the destination distance.
        if(point!=null && point.meters>=0 && fresh && meters>=0 && Math.abs(point.meters-meters)>200)point=null;
        int minutes=point!=null && point.minutes>=0?point.minutes:fresh?gpsMinutes:-1;
        int battery=DestinationPoll.INSTANCE.routeBattery;
        boolean hasMinutes=minutes>=0 && minutes<=10080;
        boolean alternate=guiding && ((now-started)/10000)%2==1;
        boolean dest=guiding&&!alternate;
        String place=dest?(RouteProgress.fresh(destinationAt,now)?destination:""):(RouteProgress.fresh(locationAt,now)?location:"");
        String pair="";
        if(alternate){
            String soc=battery>=0?battery+"%":"—";
            String time=hasMinutes?(minutes>=60?(minutes/60)+"시간 ":"")+minutes%60+"분":"—";
            pair=soc+"　"+time;
        }else if(guiding){
            String dist=RouteProgress.fresh(destinationAt,now)?distance:"";
            int remaining=point!=null && point.meters>=0?point.meters:fresh?meters:-1;
            if(remaining>=0) dist=remaining<1000?remaining+" m":String.format(java.util.Locale.US,"%.1f km",remaining/1000.0);
            String eta=RouteProgress.fresh(destinationAt,now)?RouteClock.format(arrival):"";
            pair=(dist.isEmpty()?"—":dist)+"　"+(eta.isEmpty()?"—":eta);
        }
        bar.showRoute(guiding,pair,place,alternate,dest);
    }
}
