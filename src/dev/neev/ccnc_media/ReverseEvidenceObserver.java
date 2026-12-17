package dev.neev.ccnc_media;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;

/** Reports actual reverse callbacks; silence or an uncorroborated false is unknown. */
final class ReverseEvidenceObserver {
    static final String ACTION="dev.blackr.ccnc.shortcuts.REVERSE_EVIDENCE";
    private static final String PERMISSION="android.permission.STATUS_BAR_SERVICE";
    private static Context context;
    private static Handler worker;
    private static volatile ModContext mod;
    private static final long session=(SystemClock.elapsedRealtime()<<20)^android.os.Process.myPid();
    private static long sequence;

    static synchronized void install(ModContext source,LoadedApp app){
        if(worker!=null || source==null || app==null || app.context==null
                || !"com.hkmc.system.app.rearcamera".equals(app.packageName))return;
        try{
            HandlerThread thread=new HandlerThread("ccnc-reverse-evidence");thread.start();
            worker=new Handler(thread.getLooper());context=app.context;mod=source;
            publish(false,false,SystemClock.elapsedRealtime());
        }catch(RuntimeException | LinkageError ignored){worker=null;context=null;mod=null;}
    }
    static void observed(boolean reverse){
        try{
            ModContext source=mod;
            if(source==null || !source.enabled())return;
            // Stock MicomAudioService documents that an early false callback
            // can be a dummy when the MICOM is not connected. Until connection
            // health is independently proven, false cannot establish forward.
            publish(reverse,reverse,SystemClock.elapsedRealtime());
        }catch(RuntimeException | LinkageError ignored){}
    }
    static void disable(){publish(false,false,SystemClock.elapsedRealtime());}
    private static synchronized void publish(final boolean known,final boolean reverse,final long timestamp){
        if(worker==null || context==null)return;
        final long serial=++sequence;final Context sender=context;
        worker.post(()->{
            Intent event=new Intent(ACTION).setPackage("com.mobis.splitscreen.right");
            event.putExtra("known",known);if(known)event.putExtra("reverse",reverse);
            event.putExtra("time",timestamp);event.putExtra("session",session);event.putExtra("sequence",serial);
            try{sender.sendBroadcast(event,PERMISSION);}catch(RuntimeException | LinkageError ignored){}
        });
    }
    private ReverseEvidenceObserver(){}
}
