package dev.neev.ccnc_media;

import android.app.Notification;
import android.app.NotificationManager;
import android.os.Bundle;
import android.os.Looper;
import android.os.Process;
import android.util.Log;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import java.lang.reflect.Method;

/** Diagnostic-only zygote hook: never changes or delays a notification. */
final class DatcNoticeObserver {
    private static boolean installed;
    static synchronized boolean install(){
        if(installed)return true;
        try{
            Method target=NotificationManager.class.getDeclaredMethod("notify",String.class,int.class,Notification.class);
            Bridge.hookMethod(target,new MethodHook(){@Override protected void beforeHookedMethod(Param p){
                if(Process.myUid()!=1000 || p.args==null || p.args.length!=3
                        || !"DATCService".equals(p.args[0]) || !Integer.valueOf(0).equals(p.args[1])
                        || !(p.args[2] instanceof Notification))return;
                try{
                    Notification notice=(Notification)p.args[2];Bundle extras=notice.extras;
                    CharSequence text=extras==null?null:extras.getCharSequence(Notification.EXTRA_TEXT);
                    int category=DatcAirNoticePolicy.category(text);
                    Log.i("CcncDatcObserver","DATC notification category="+category
                            +" textPresent="+(text!=null)+" main="+(Looper.myLooper()==Looper.getMainLooper())
                            +" pid="+Process.myPid());
                }catch(RuntimeException | LinkageError ignored){}
            }});
            installed=true;return true;
        }catch(Exception | LinkageError ignored){return false;}
    }
    private DatcNoticeObserver(){}
}
