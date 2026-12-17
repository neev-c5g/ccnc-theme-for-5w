package dev.neev.ccnc_media;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.res.Resources;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Moves only stock Bluetooth connection notifications after a split-host ACK. */
final class BluetoothDisconnectNoticeFilter {
    private static final String PACKAGE="com.android.btsettings";
    private static boolean installed;
    static synchronized void install(final ModContext mod,LoadedApp app){
        if(installed || app==null || !PACKAGE.equals(app.packageName) || app.context==null)return;
        try{
            Resources res=app.context.getResources();
            BluetoothConnectionEvents.Event[] events=BluetoothConnectionEvents.Event.values();
            int[] ids=new int[events.length];int found=0;
            for(int i=0;i<events.length;i++){ids[i]=res.getIdentifier(events[i].resourceName,"string",PACKAGE);if(ids[i]!=0)found++;}
            int notificationId=res.getIdentifier("bt_state_connected","string",PACKAGE);
            if(found==0 || notificationId==0){mod.log("Bluetooth notice resources unavailable");return;}
            final BluetoothNoticeTracker tracker=new BluetoothNoticeTracker(new BluetoothConnectionEvents(ids));
            Class<?> utils=Class.forName("com.android.settings2.bluetooth.iP",false,app.classLoader);
            Method display=utils.getDeclaredMethod("a",String.class,Context.class,Integer.TYPE);
            if(!Modifier.isStatic(display.getModifiers()) || display.getReturnType()!=Void.TYPE)return;
            display.setAccessible(true);
            final BluetoothNoticeDispatcher dispatcher=new BluetoothNoticeDispatcher(app.context,mod,notificationId);
            Method notify=NotificationManager.class.getDeclaredMethod("notify",String.class,Integer.TYPE,Notification.class);
            Bridge.hookMethod(notify,new MethodHook(){@Override protected void beforeHookedMethod(Param call){
                Object[] a=call.args;
                if(a==null || a.length!=3 || !(call.thisObject instanceof NotificationManager)
                        || !(a[2] instanceof Notification))return;
                if(dispatcher.defer((NotificationManager)call.thisObject,a[0],a[1],(Notification)a[2],tracker.current()))call.setResult(null);
            }});
            Bridge.hookMethod(display,new MethodHook(){
                @Override protected void beforeHookedMethod(Param call){Object[] a=call.args;tracker.enter(a!=null && a.length==3 && a[2] instanceof Integer ? (Integer)a[2] : 0);}
                @Override protected void afterHookedMethod(Param call){tracker.exit();}
            });
            installed=true;mod.log("Bluetooth notice bridge installed");
        }catch(Exception | LinkageError ignored){mod.log("Bluetooth notice bridge unavailable");}
    }
    private BluetoothDisconnectNoticeFilter(){}
}
