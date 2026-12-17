package dev.neev.ccnc_media;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.ref.WeakReference;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Optional camera-window observer; it never infers reverse gear. */
final class CameraVisibilityObserver {
    static final String ACTION="dev.blackr.ccnc.shortcuts.CAMERA_VISIBILITY";
    private static final String CAMERA_PACKAGE="com.hkmc.system.app.rearcamera";
    private static final String RECEIVER_PACKAGE="com.mobis.splitscreen.right";
    private static final String PERMISSION="android.permission.STATUS_BAR_SERVICE";
    private static final long HEARTBEAT_MS=500;
    private static boolean installed;
    private static Context context;
    private static ModContext mod;
    private static Handler ui;
    private static volatile WeakReference<View> watched=new WeakReference<View>(null);
    private static final long session=(SystemClock.elapsedRealtime()<<20)^android.os.Process.myPid();
    private static long sequence;
    private static String lastSummary="";
    private static final Runnable heartbeat=new Runnable(){
        @Override public void run(){publish();if(ui!=null)ui.postDelayed(this,HEARTBEAT_MS);}
    };

    static synchronized void install(final ModContext source,LoadedApp app){
        if(installed || source==null || app==null || app.context==null || !CAMERA_PACKAGE.equals(app.packageName))return;
        try {
            Class<?> manager=Class.forName("android.view.WindowManagerImpl",false,app.classLoader);
            Method add=manager.getDeclaredMethod("addView",View.class,ViewGroup.LayoutParams.class);
            Method remove=manager.getDeclaredMethod("removeView",View.class);
            Method removeNow=manager.getDeclaredMethod("removeViewImmediate",View.class);
            Method visibility=View.class.getDeclaredMethod("setVisibility",int.class);
            ui=new Handler(Looper.getMainLooper());context=app.context;mod=source;
            // Once the first hook is installed, do not retry partial installation.
            // Unknown is sent instead of incorrectly claiming a hidden camera.
            installed=true;
            Bridge.hookMethod(add,new MethodHook(){@Override protected void afterHookedMethod(Param p){
                if(p.hasThrowable() || p.args==null || p.args.length!=2 || !(p.args[0] instanceof View)
                        || !(p.args[1] instanceof WindowManager.LayoutParams))return;
                final View view=(View)p.args[0];final WindowManager.LayoutParams params=(WindowManager.LayoutParams)p.args[1];
                if(isCamera(params))ui.post(()->track(view));
            }});
            MethodHook removed=new MethodHook(){@Override protected void afterHookedMethod(Param p){
                if(!p.hasThrowable() && p.args!=null && p.args.length==1 && p.args[0] instanceof View){
                    final View view=(View)p.args[0];ui.post(()->{if(watched.get()==view){watched=new WeakReference<View>(null);publish();}});
                }
            }};
            Bridge.hookMethod(remove,removed);Bridge.hookMethod(removeNow,removed);
            Bridge.hookMethod(visibility,new MethodHook(){@Override protected void afterHookedMethod(Param p){
                if(!p.hasThrowable() && p.thisObject!=null && p.thisObject==watched.get())ui.post(()->publish());
            }});
            ui.post(()->{observeExisting();ui.removeCallbacks(heartbeat);heartbeat.run();});
        }catch(Exception | LinkageError ignored){
            if(ui!=null)ui.post(()->{watched=new WeakReference<View>(null);publish();});
        }
    }

    static void disable(){if(ui!=null)ui.post(()->{watched=new WeakReference<View>(null);publish();});}
    static void enable(){if(ui!=null)ui.post(()->observeExisting());}

    private static boolean isCamera(WindowManager.LayoutParams p){
        return p!=null && p.type==2035 && "AvmCamera".contentEquals(String.valueOf(p.getTitle()));
    }
    private static void track(View view){
        if(view==null || !(view.getLayoutParams() instanceof WindowManager.LayoutParams)
                || !isCamera((WindowManager.LayoutParams)view.getLayoutParams())){watched=new WeakReference<View>(null);publish();return;}
        View previous=watched.get();
        if(previous!=null && previous!=view && previous.isAttachedToWindow()){
            watched=new WeakReference<View>(null);publish();return;
        }
        watched=new WeakReference<View>(view);publish();
    }
    private static void observeExisting(){
        try {
            Class<?> cls=Class.forName("android.view.WindowManagerGlobal");
            Object manager=cls.getMethod("getInstance").invoke(null);
            Field field=cls.getDeclaredField("mViews");field.setAccessible(true);Object views=field.get(manager);
            int count=views instanceof List?((List<?>)views).size():Array.getLength(views);
            View found=null;
            for(int i=0;i<count;i++){
                Object entry=views instanceof List?((List<?>)views).get(i):Array.get(views,i);
                if(!(entry instanceof View))continue;
                View view=(View)entry;ViewGroup.LayoutParams raw=view.getLayoutParams();
                if(!(raw instanceof WindowManager.LayoutParams) || !isCamera((WindowManager.LayoutParams)raw))continue;
                if(found!=null && found!=view){watched=new WeakReference<View>(null);publish();return;}
                found=view;
            }
            if(found!=null)track(found);else {watched=new WeakReference<View>(null);publish();}
        }catch(Exception | LinkageError ignored){watched=new WeakReference<View>(null);publish();}
    }
    private static void publish(){
        if(context==null)return;
        int state=CameraVisibilityPolicy.UNKNOWN;
        String summary="unknown no-window";
        try {
            View view=watched.get();
            if(mod!=null && mod.enabled() && view!=null){
                ViewGroup.LayoutParams raw=view.getLayoutParams();
                boolean matched=raw instanceof WindowManager.LayoutParams && isCamera((WindowManager.LayoutParams)raw);
                boolean attached=view.isAttachedToWindow(),shown=view.isShown();
                int viewVisibility=view.getVisibility(),windowVisibility=view.getWindowVisibility();
                state=CameraVisibilityPolicy.classify(matched,attached,viewVisibility,windowVisibility,shown);
                summary="state="+state+" matched="+matched+" attached="+attached+" view="+viewVisibility+" window="+windowVisibility+" shown="+shown;
            }
        }catch(RuntimeException | LinkageError ignored){state=CameraVisibilityPolicy.UNKNOWN;}
        if(mod!=null && mod.enabled() && !summary.equals(lastSummary)){lastSummary=summary;mod.log("camera-visibility "+summary);}
        Intent event=new Intent(ACTION).setPackage(RECEIVER_PACKAGE);
        event.putExtra("known",state!=CameraVisibilityPolicy.UNKNOWN);
        if(state!=CameraVisibilityPolicy.UNKNOWN)event.putExtra("visible",state==CameraVisibilityPolicy.VISIBLE);
        event.putExtra("time",SystemClock.elapsedRealtime());event.putExtra("session",session);event.putExtra("sequence",++sequence);
        // The camera app runs as system. A plain sendBroadcast there makes Android log a
        // "without a qualified user" warning on every heartbeat, so name the user.
        try{context.sendBroadcastAsUser(event,android.os.Process.myUserHandle(),PERMISSION);}catch(RuntimeException | LinkageError ignored){}
    }
    private CameraVisibilityObserver(){}
}
