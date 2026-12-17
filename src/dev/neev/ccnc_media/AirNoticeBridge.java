package dev.neev.ccnc_media;

import android.app.Notification;
import android.app.NotificationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.ResultReceiver;
import android.os.SystemClock;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** Intercepts only the verified OEM air-blocking message, with draw ACK and stock fallback. */
final class AirNoticeBridge {
    private static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
    private static final AtomicLong ids=new AtomicLong(),stockVersion=new AtomicLong();
    private static volatile ResultReceiver host;
    private static volatile long hostAt;
    private static boolean installed;
    static synchronized void install(final ModContext mod,final LoadedApp app){
        if(installed||app==null||app.context==null||!"com.mnsoft.navi".equals(app.packageName))return;
        try{
            Class<?> type=Class.forName("com.mnsoft.navi.g.a",false,app.classLoader);
            Method osd=type.getDeclaredMethod("a",int.class,int.class,int.class,String.class,byte[].class);
            if(!Modifier.isStatic(osd.getModifiers())||osd.getReturnType()!=Void.TYPE)return;
            Method notify=NotificationManager.class.getDeclaredMethod("notify",String.class,int.class,Notification.class);
            Bridge.hookMethod(notify,new MethodHook(){@Override protected void beforeHookedMethod(Param p){
                if(p.args!=null&&p.args.length==3&&"Java_Layer".equals(p.args[0])&&Integer.valueOf(1).equals(p.args[1]))stockVersion.incrementAndGet();
            }});
            Bridge.hookMethod(osd,new MethodHook(){@Override protected void beforeHookedMethod(Param p){
                if(!mod.enabled()||p.args==null||p.args.length!=5||!(p.args[0] instanceof Integer)
                        ||!(p.args[3] instanceof String)||!AirNoticeGate.matches((Integer)p.args[0],(String)p.args[3])
                        ||Looper.myLooper()==Looper.getMainLooper())return;
                ResultReceiver target=host;long start=SystemClock.elapsedRealtime(),cached=hostAt;
                if(target==null||start<cached||start-cached>2200)return;
                final long id=ids.incrementAndGet(),version=stockVersion.get(),deadline=start+300;
                final long[] received={0};final CountDownLatch latch=new CountDownLatch(1);
                ResultReceiver callback=new ResultReceiver(null){@Override protected void onReceiveResult(int code,Bundle data){
                    if(code==1&&data!=null){received[0]=data.getLong("id",0);latch.countDown();}
                }};
                Bundle request=new Bundle();request.putLong("id",id);request.putLong("expires",deadline);
                request.putString("text",AirNoticeGate.TEXT);request.putParcelable("reply",AppSlotSheet.remoteReceiver(callback));
                try{
                    target.send(1,request);
                    latch.await(250,TimeUnit.MILLISECONDS);
                    long now=SystemClock.elapsedRealtime();
                    if(AirNoticeGate.suppress(id,received[0],start,now,deadline,version,stockVersion.get(),mod.enabled())){
                        p.setResult(null);return;
                    }
                }catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
                catch(RuntimeException ignored){}
                Bundle cancel=new Bundle();cancel.putLong("id",id);
                try{target.send(2,cancel);}catch(RuntimeException ignored){}
            }});
            HandlerThread thread=new HandlerThread("ccnc-air-notice-host");thread.start();final Handler worker=new Handler(thread.getLooper());
            worker.post(new Runnable(){public void run(){
                try{Bundle r=app.context.getContentResolver().call(CONFIG,"air_notice_host",null,null);host=r==null?null:(ResultReceiver)r.getParcelable("host");hostAt=SystemClock.elapsedRealtime();}
                catch(RuntimeException ignored){host=null;hostAt=0;}
                worker.postDelayed(this,1000);
            }});
            installed=true;mod.log("Air notice bridge installed");
        }catch(Exception e){mod.log("Air notice bridge unavailable");}catch(LinkageError e){mod.log("Air notice bridge unavailable");}
    }
    private AirNoticeBridge(){}
}
