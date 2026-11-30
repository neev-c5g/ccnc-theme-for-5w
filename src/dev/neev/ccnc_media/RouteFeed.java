package dev.neev.ccnc_media;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.SystemClock;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Requests the same current-location and final-destination records used by stock voice navigation. */
final class RouteFeed {
    private static final String PREFIX = "com.hkmc.intent.action.";
    private final Activity activity;
    private final RouteBarView bar;
    private final AppSlot settings;
    private final Handler ui = new Handler();
    private ExecutorService worker;
    private boolean guiding, reading;
    private int generation;
    private long started, destinationAt, locationAt;
    private String location="", destination="", distance="", arrival="";
    private int[] battery;
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (worker == null) return;
            if ((PREFIX+"Response_Info_CurrentLoc").equals(i.getAction())) {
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
        if(worker!=null)return;
        IntentFilter f=new IntentFilter(PREFIX+"Response_Info_CurrentLoc");
        f.addAction(PREFIX+"Response_Info_Destination");
        activity.registerReceiver(receiver,f);
        worker=Executors.newSingleThreadExecutor();
        started=SystemClock.elapsedRealtime();
        tick.run();
    }
    void stop(){
        if(worker==null)return;
        activity.unregisterReceiver(receiver);ui.removeCallbacks(tick);worker.shutdownNow();worker=null;
        generation++;reading=false;battery=null;destination="";location="";arrival="";distance="";
    }
    void refreshSettings(){
        String target=settings.routeTarget();
        boolean media="미디어 재생·일시정지".equals(target);
        boolean pause=media && settings.isPlaying();
        bar.configure(settings.routePlacement(), media?(pause?9:8):"설정".equals(target)?10:7,media?(pause?"일시정지":"재생"):target);
    }
    private void request(String record){
        activity.sendBroadcast(new Intent(PREFIX+"Request_Info_"+record).setPackage("com.mnsoft.navi").addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY));
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(worker==null)return;
        if(!bar.isShown()){ui.postDelayed(this,500);return;}
        boolean next=GuidanceProxy.guiding();
        if(guiding!=next){guiding=next;generation++;battery=null;destination="";arrival="";distance="";started=SystemClock.elapsedRealtime();}
        refreshSettings();request("CurrentLoc");
        if(guiding){
            request("Destination");
            if(!reading){
                final int epoch=generation;
                final ExecutorService owner=worker;
                reading=true;
                owner.execute(()->{
                    int[] current=ArrivalInfoReader.read();
                    ui.post(()->{if(worker!=owner)return;reading=false;if(epoch==generation){battery=current;render();}});
                });
            }
        }
        render();ui.postDelayed(this,1000);
    }};
    private void render(){
        long now=SystemClock.elapsedRealtime();
        boolean alternate=guiding && ((now-started)/10000)%2==1 && battery!=null;
        boolean dest=guiding&&!alternate;
        String place=dest?(now-destinationAt<4000?destination:""):(now-locationAt<4000?location:"");
        String pair="";
        if(alternate){
            int minutes=battery[1];
            pair=battery[0]+"%　"+(minutes>=60?(minutes/60)+"시간 ":"")+minutes%60+"분";
        }else if(guiding && now-destinationAt<4000) pair=(distance+"　"+RouteClock.format(arrival,battery==null?-1:battery[1])).trim();
        bar.showRoute(guiding,pair,place,alternate,dest);
    }
}
